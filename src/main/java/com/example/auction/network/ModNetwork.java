package com.example.auction.network;

import com.example.auction.AuctionMod;
import com.example.auction.auction.AuctionSavedData;
import com.example.auction.client.ClientNetworkHandler;
import com.example.auction.data.MarketSavedData;
import com.example.auction.market.MarketListing;
import com.example.auction.market.MobListingGenerator;
import com.example.auction.network.payload.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class ModNetwork {

    // ── エラー色定数 ─────────────────────────────────────
    public static final int COLOR_ERROR   = 0xFF4444; // 赤: 残高不足・取消不可など
    public static final int COLOR_WARN    = 0xFF8844; // 橙: バリデーション系
    public static final int COLOR_SUCCESS = 0x44FF88; // 緑（必要時）

    private static final String VERSION = "1";

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(AuctionMod.MOD_ID, "main"),
        () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        int id = 0;

        // ── S→C ─────────────────────────────────────────
        CHANNEL.messageBuilder(OpenMarketPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenMarketPayload::encode)
            .decoder(OpenMarketPayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleOpenMarket()))
            .add();
        CHANNEL.messageBuilder(SyncListingsPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncListingsPayload::encode)
            .decoder(SyncListingsPayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleSyncListings(msg)))
            .add();
        CHANNEL.messageBuilder(ErrorMessagePayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(ErrorMessagePayload::encode)
            .decoder(ErrorMessagePayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleErrorMessage(msg)))
            .add();
        CHANNEL.messageBuilder(OpenAuctionPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenAuctionPayload::encode)
            .decoder(OpenAuctionPayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleOpenAuction()))
            .add();
        CHANNEL.messageBuilder(SyncAuctionPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncAuctionPayload::encode)
            .decoder(SyncAuctionPayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleSyncAuction(msg)))
            .add();

        // ── C→S ─────────────────────────────────────────
        CHANNEL.messageBuilder(BuyPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(BuyPayload::encode)
            .decoder(BuyPayload::decode)
            .consumerMainThread(ModNetwork::handleBuy)
            .add();
        CHANNEL.messageBuilder(SellPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(SellPayload::encode)
            .decoder(SellPayload::decode)
            .consumerMainThread(ModNetwork::handleSell)
            .add();
        CHANNEL.messageBuilder(CancelListingPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(CancelListingPayload::encode)
            .decoder(CancelListingPayload::decode)
            .consumerMainThread(ModNetwork::handleCancelListing)
            .add();
        CHANNEL.messageBuilder(BidPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(BidPayload::encode)
            .decoder(BidPayload::decode)
            .consumerMainThread(ModNetwork::handleBid)
            .add();
        CHANNEL.messageBuilder(SellAuctionPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(SellAuctionPayload::encode)
            .decoder(SellAuctionPayload::decode)
            .consumerMainThread(MarketPackets::handleSellAuction)
            .add();
        CHANNEL.messageBuilder(CancelAuctionPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(CancelAuctionPayload::encode)
            .decoder(CancelAuctionPayload::decode)
            .consumerMainThread(MarketPackets::handleCancelAuction)
            .add();
    }

    // ── C→S ハンドラ ─────────────────────────────────────

    private static void handleBuy(BuyPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        MarketSavedData data = MarketSavedData.get(sp.serverLevel());
        boolean ok = data.purchase(sp.getUUID(), sp.getName().getString(), payload.listingId());
        if (ok) {
            data.getListing(payload.listingId()).ifPresent(l ->
                sp.getInventory().placeItemBackInInventory(l.getItemStack()));
            sp.sendSystemMessage(Component.literal(
                "購入完了！ 残高: ¥" + String.format("%,d", data.getBalance(sp.getUUID()))));
            MobListingGenerator.replenishMarketIfNeeded(data);
        } else {
            sendError(sp, "購入失敗（残高不足 or 売切）", COLOR_ERROR);
        }
        syncListingsToPlayer(sp, data);
    }

    private static void handleSell(SellPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        if (payload.price() <= 0) return;

        MarketSavedData data = MarketSavedData.get(sp.serverLevel());

        var held = sp.getMainHandItem();
        if (held.isEmpty()) {
            sendError(sp, "手にアイテムを持ってください", COLOR_WARN);
            return;
        }

        String itemName = held.getHoverName().getString();

        data.addListing(new MarketListing(
            UUID.randomUUID(),
            sp.getName().getString(),
            sp.getUUID(),
            held.copy(),
            payload.price()
        ));
        held.shrink(held.getCount());
        sp.sendSystemMessage(Component.literal(
            itemName + " を ¥" + String.format("%,d", payload.price()) + " で出品しました"));
        syncListingsToPlayer(sp, data);
    }

    private static void handleCancelListing(CancelListingPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        MarketSavedData data = MarketSavedData.get(sp.serverLevel());

        var opt = data.getListing(payload.listingId());
        if (opt.isEmpty()) {
            sendError(sp, "出品が見つかりません", COLOR_WARN);
            return;
        }
        var listing = opt.get();

        // 本人確認
        if (!listing.getSellerId().equals(sp.getUUID())) {
            sendError(sp, "自分の出品のみ取消できます", COLOR_WARN);
            return;
        }

        String itemName = listing.getItemStack().getHoverName().getString();

        data.removeListing(payload.listingId());
        sp.getInventory().placeItemBackInInventory(listing.getItemStack());

        sp.sendSystemMessage(Component.literal(itemName + " の出品を取消しました"));
        syncListingsToPlayer(sp, data);
    }

    private static void handleBid(BidPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        if (payload.amount() <= 0) return;

        AuctionSavedData auctionData = AuctionSavedData.get(sp.serverLevel());
        MarketSavedData marketData = MarketSavedData.get(sp.serverLevel());

        long balance = marketData.getBalance(sp.getUUID());
        if (balance < payload.amount()) {
            sendError(sp,
                "残高不足です (残高: ¥" + String.format("%,d", balance) + ")",
                COLOR_ERROR);
            syncAuctionToPlayer(sp, auctionData, marketData);
            return;
        }

        boolean ok = auctionData.placeBid(
            payload.listingId(), sp.getName().getString(), payload.amount());

        if (ok) {
            sp.sendSystemMessage(Component.literal(
                "入札しました: ¥" + String.format("%,d", payload.amount())));
            String itemName = auctionData.getListing(payload.listingId())
                .map(l -> l.stack.getHoverName().getString())
                .orElse("不明なアイテム");
            Component broadcast = Component.literal(
                "[オークション] " + sp.getName().getString() +
                " が " + itemName +
                " に ¥" + String.format("%,d", payload.amount()) + " で入札しました");
            sp.getServer().getPlayerList().getPlayers()
                .forEach(p -> p.sendSystemMessage(broadcast));
        } else {
            sendError(sp, "入札失敗（終了済み or 金額不足）", COLOR_ERROR);
        }
        syncAuctionToPlayer(sp, auctionData, marketData);
    }

    // ── ヘルパー ─────────────────────────────────────────

    public static void sendToPlayer(ServerPlayer sp, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), message);
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    /** GUI内エラーラベルをプレイヤーに送信（color は 0xRRGGBB） */
    public static void sendError(ServerPlayer sp, String message, int color) {
        sendToPlayer(sp, new ErrorMessagePayload(message, color));
    }

    /** デフォルト赤エラー */
    public static void sendError(ServerPlayer sp, String message) {
        sendError(sp, message, COLOR_ERROR);
    }

    public static void syncListingsToPlayer(ServerPlayer sp, MarketSavedData data) {
        List<SyncListingsPayload.ListingDto> dtos = data.getActiveListings()
            .stream()
            .map(SyncListingsPayload.ListingDto::from)
            .toList();
        sendToPlayer(sp, new SyncListingsPayload(dtos, data.getBalance(sp.getUUID())));
    }

    public static void syncAuctionToPlayer(ServerPlayer sp, AuctionSavedData auctionData,
                                           MarketSavedData marketData) {
        List<SyncAuctionPayload.AuctionDto> dtos = auctionData.getAll()
            .stream()
            .filter(l -> !l.isExpired())
            .map(SyncAuctionPayload.AuctionDto::from)
            .toList();
        sendToPlayer(sp, new SyncAuctionPayload(dtos, marketData.getBalance(sp.getUUID())));
    }
}
