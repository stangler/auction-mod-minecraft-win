package com.example.auction.network.payload;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/** C→S: オークション出品取消リクエスト */
public record CancelAuctionPayload(UUID listingId) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(listingId);
    }

    public static CancelAuctionPayload decode(FriendlyByteBuf buf) {
        return new CancelAuctionPayload(buf.readUUID());
    }
}
