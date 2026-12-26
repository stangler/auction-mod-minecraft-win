package com.example.auction.network.payload;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/** C→S: オークション入札リクエスト */
public record BidPayload(UUID listingId, long amount) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(listingId);
        buf.writeLong(amount);
    }

    public static BidPayload decode(FriendlyByteBuf buf) {
        return new BidPayload(buf.readUUID(), buf.readLong());
    }
}
