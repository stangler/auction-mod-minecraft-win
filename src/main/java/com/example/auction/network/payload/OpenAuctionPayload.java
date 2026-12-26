package com.example.auction.network.payload;

import net.minecraft.network.FriendlyByteBuf;

/** S→C: オークションGUIを開く命令 */
public record OpenAuctionPayload() {

    public void encode(FriendlyByteBuf buf) {
    }

    public static OpenAuctionPayload decode(FriendlyByteBuf buf) {
        return new OpenAuctionPayload();
    }
}
