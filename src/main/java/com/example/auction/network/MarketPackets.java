package com.example.auction.network;

import com.example.auction.AuctionMod;
import com.example.auction.auction.AuctionListing;
import com.example.auction.auction.AuctionSavedData;
import com.example.auction.data.MarketSavedData;
import com.example.auction.network.payload.CancelAuctionPayload;
import com.example.auction.network.payload.SellAuctionPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class MarketPackets {

    // ===== オークション出品ハンドラ (C→S) =====
    public static void handleSellAuction(SellAuctionPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;

        MarketSavedData marketData = MarketSavedData.get(sp.serverLevel());

        // 出品上限チェック（プレイヤーあたり3件まで）
        AuctionSavedData auctionData = AuctionSavedData.get(sp.serverLevel());
        long myListings = auctionData.getAll().stream()
            .filter(l -> !l.isExpired() && l.sellerUUID.equals(sp.getUUID()))
            .count();
        if (myListings >= 3) {
            ModNetwork.sendError(sp, "出品上限に達しています (上限: 3件)", ModNetwork.COLOR_WARN);
            return;
        }

        // mainhand からアイテム取得（サーバー側で確認）
        var held = sp.getMainHandItem();
        if (held.isEmpty()) {
            ModNetwork.sendError(sp, "手にアイテムを持ってください", ModNetwork.COLOR_WARN);
            return;
        }

        long startPrice = Math.max(1L, payload.startPrice());
        long durationMs = payload.validatedDuration();

        var listing = new AuctionListing(
            sp.getUUID(),
            sp.getName().getString(),
            held.copyWithCount(1),
            startPrice,
            durationMs
        );

        // インベントリから 1個消費
        held.shrink(1);

        auctionData.addListing(listing);

        String label = durationLabel(durationMs);
        sp.sendSystemMessage(Component.literal(
            "[オークション] " + listing.stack.getHoverName().getString() +
            " を ¥" + String.format("%,d", startPrice) +
            " スタートで " + label + " 出品しました"));

        AuctionMod.LOGGER.info("[AuctionMod] auction listed: {} by {} for {}",
            listing.stack.getHoverName().getString(), sp.getName().getString(), label);

        // 全プレイヤーへ同期
        sp.getServer().getPlayerList().getPlayers().forEach(p ->
            ModNetwork.syncAuctionToPlayer(p, auctionData, marketData));
    }

    // ===== オークション出品取消ハンドラ (C→S) =====
    public static void handleCancelAuction(CancelAuctionPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;

        AuctionSavedData auctionData = AuctionSavedData.get(sp.serverLevel());
        MarketSavedData marketData   = MarketSavedData.get(sp.serverLevel());

        var opt = auctionData.getListing(payload.listingId());
        if (opt.isEmpty()) {
            ModNetwork.sendError(sp, "出品が見つかりません", ModNetwork.COLOR_WARN);
            return;
        }
        var listing = opt.get();

        // 本人確認
        if (!listing.sellerUUID.equals(sp.getUUID())) {
            ModNetwork.sendError(sp, "自分の出品のみ取消できます", ModNetwork.COLOR_WARN);
            return;
        }

        // 入札済みは取消不可
        if (listing.hasBid()) {
            ModNetwork.sendError(sp, "入札済みのオークションは取消できません", ModNetwork.COLOR_ERROR);
            return;
        }

        String itemName = listing.stack.getHoverName().getString();

        // 出品削除してアイテム返却
        auctionData.removeListing(payload.listingId());
        sp.getInventory().placeItemBackInInventory(listing.stack.copy());

        sp.sendSystemMessage(Component.literal(itemName + " のオークション出品を取消しました"));

        AuctionMod.LOGGER.info("[AuctionMod] auction cancelled: {} by {}",
            itemName, sp.getName().getString());

        sp.getServer().getPlayerList().getPlayers()
            .forEach(p -> ModNetwork.syncAuctionToPlayer(p, auctionData, marketData));
    }

    private static String durationLabel(long ms) {
        if (ms == SellAuctionPayload.DURATION_1HOUR)  return "1時間";
        if (ms == SellAuctionPayload.DURATION_30MIN)  return "30分";
        return "3分";
    }
}
