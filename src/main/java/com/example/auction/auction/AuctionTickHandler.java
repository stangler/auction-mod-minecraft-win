package com.example.auction.auction;

import com.example.auction.AuctionMod;
import com.example.auction.data.MarketSavedData;
import com.example.auction.market.MobConstants;
import com.example.auction.market.MobListingGenerator;
import com.example.auction.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

public class AuctionTickHandler {

    private static final int CHECK_INTERVAL = 100;
    private int ticker = 0;

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel level)) return;
        if (!level.equals(level.getServer().overworld())) return;

        if (++ticker < CHECK_INTERVAL) return;
        ticker = 0;

        AuctionSavedData auctionData = AuctionSavedData.get(level);
        MarketSavedData  marketData  = MarketSavedData.get(level);

        List<AuctionListing> expired = auctionData.getExpired();
        if (expired.isEmpty()) return;

        for (AuctionListing listing : expired) {
            settle(listing, level, auctionData, marketData);
        }

        // モブ出品の自動補充（落札/流札で減った分を補う）
        MobListingGenerator.replenishAuctionIfNeeded(auctionData);

        // 全員にオークション一覧を再sync
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            ModNetwork.syncAuctionToPlayer(player, auctionData, marketData);
        }
    }

    // ── 判定ヘルパー ─────────────────────────────────────────

    private static boolean isMobSeller(AuctionListing listing) {
        return listing.sellerUUID.equals(MobConstants.mobUUID(listing.sellerName));
    }

    /** オフラインのプレイヤーの実際のUUIDを、サーバーのプロフィールキャッシュから引く */
    private static UUID offlinePlayerId(ServerLevel level, String name) {
        var cache = level.getServer().getProfileCache();
        if (cache != null) {
            var profile = cache.get(name);
            if (profile.isPresent() && profile.get().getId() != null) {
                return profile.get().getId();
            }
        }
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    // ── 落札・流札処理 ────────────────────────────────────────

    private void settle(AuctionListing listing,
                        ServerLevel level,
                        AuctionSavedData auctionData,
                        MarketSavedData marketData) {

        if (listing.hasBid()) {
            if (MobConstants.isMobName(listing.topBidderName)) {
                // モブ落札: 残高を徴収し、アイテムは破棄
                UUID mobId = MobConstants.mobUUID(listing.topBidderName);
                marketData.addBalance(mobId, -listing.currentBid);
                AuctionMod.LOGGER.info(
                    "[AuctionMod] モブ落札（アイテム破棄）: {} ← {} ¥{}",
                    listing.stack.getHoverName().getString(),
                    listing.topBidderName,
                    listing.currentBid);
            } else {
                ServerPlayer winner = level.getServer()
                    .getPlayerList().getPlayerByName(listing.topBidderName);

                if (winner != null) {
                    // オンライン → 直接付与
                    winner.getInventory().placeItemBackInInventory(listing.stack.copy());
                    marketData.addBalance(winner.getUUID(), -listing.currentBid);
                    winner.sendSystemMessage(Component.literal(
                        "[AuctionMod] 落札アイテムを受け取りました: " +
                        listing.stack.getHoverName().getString()));
                } else {
                    // オフライン → キュー登録
                    UUID id = offlinePlayerId(level, listing.topBidderName);
                    marketData.addBalance(id, -listing.currentBid);
                    marketData.addPendingItem(id, listing.stack);
                    AuctionMod.LOGGER.info(
                        "[AuctionMod] 落札アイテムをキューに追加: {} → {}",
                        listing.stack.getHoverName().getString(),
                        listing.topBidderName);
                }
            }

            // 落札額を出品者へ（手数料控除・モブ出品者は手数料なし）
            long fee    = isMobSeller(listing) ? 0L : MarketSavedData.calcFee(listing.currentBid);
            long payout = listing.currentBid - fee;
            marketData.addBalance(listing.sellerUUID, payout);

            // オンラインのプレイヤー出品者に手数料通知
            if (!isMobSeller(listing)) {
                ServerPlayer seller = level.getServer()
                    .getPlayerList().getPlayerByName(listing.sellerName);
                if (seller != null) {
                    seller.sendSystemMessage(Component.literal(String.format(
                        "[AuctionMod] %s 落札！ 手数料¥%,d控除 → 受取¥%,d",
                        listing.stack.getHoverName().getString(), fee, payout)));
                }
            }

        } else {
            if (isMobSeller(listing)) {
                AuctionMod.LOGGER.info(
                    "[AuctionMod] 流札（モブ出品）破棄: {}",
                    listing.stack.getHoverName().getString());
            } else {
                ServerPlayer seller = level.getServer()
                    .getPlayerList().getPlayerByName(listing.sellerName);

                if (seller != null) {
                    // オンライン → 直接返却
                    seller.getInventory().placeItemBackInInventory(listing.stack.copy());
                    seller.sendSystemMessage(Component.literal(
                        "[AuctionMod] 流札のため返却: " +
                        listing.stack.getHoverName().getString()));
                } else {
                    // オフライン → キュー登録
                    marketData.addPendingItem(listing.sellerUUID, listing.stack);
                    AuctionMod.LOGGER.info(
                        "[AuctionMod] 流札アイテムをキューに追加（返却）: {} → {}",
                        listing.stack.getHoverName().getString(),
                        listing.sellerName);
                }
            }
        }

        auctionData.removeListing(listing.id);
    }
}
