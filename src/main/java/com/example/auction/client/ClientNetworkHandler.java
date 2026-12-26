package com.example.auction.client;

import com.example.auction.network.payload.ErrorMessagePayload;
import com.example.auction.network.payload.SyncAuctionPayload;
import com.example.auction.network.payload.SyncListingsPayload;

/**
- クライアント専用パケットハンドラ
- 仮実装: 画面の移植時に中身を入れる
 */
public class ClientNetworkHandler {

    public static void handleOpenMarket() {
    }

    public static void handleSyncListings(SyncListingsPayload payload) {
    }

    public static void handleOpenAuction() {
    }

    public static void handleSyncAuction(SyncAuctionPayload payload) {
    }

    public static void handleErrorMessage(ErrorMessagePayload payload) {
    }
}
