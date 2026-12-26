package com.example.auction.client;

import com.example.auction.network.payload.ErrorMessagePayload;
import com.example.auction.network.payload.SyncAuctionPayload;
import com.example.auction.network.payload.SyncListingsPayload;
import net.minecraft.client.Minecraft;

/**
- クライアント専用パケットハンドラ
- オークション側は画面の移植時に中身を入れる
 */
public class ClientNetworkHandler {

    public static void handleOpenMarket() {
        Minecraft.getInstance().setScreen(new FleaMarketScreen());
    }

    public static void handleSyncListings(SyncListingsPayload payload) {
        if (Minecraft.getInstance().screen instanceof FleaMarketScreen screen) {
            screen.updateListings(payload.listings(), payload.balance());
        }
    }

    public static void handleOpenAuction() {
    }

    public static void handleSyncAuction(SyncAuctionPayload payload) {
    }

    public static void handleErrorMessage(ErrorMessagePayload payload) {
        if (Minecraft.getInstance().screen instanceof FleaMarketScreen screen) {
            screen.showStatus(payload.message(), payload.color());
        }
    }
}
