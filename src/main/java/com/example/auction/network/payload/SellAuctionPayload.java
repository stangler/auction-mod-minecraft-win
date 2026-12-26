package com.example.auction.network.payload;

import net.minecraft.network.FriendlyByteBuf;

/** C→S: オークション出品リクエスト */
public record SellAuctionPayload(long startPrice, long durationMs) {

    public static final long DURATION_3MIN  = 3L  * 60 * 1000;
    public static final long DURATION_30MIN = 30L * 60 * 1000;
    public static final long DURATION_1HOUR = 60L * 60 * 1000;

    private static final long[] VALID = { DURATION_3MIN, DURATION_30MIN, DURATION_1HOUR };

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarLong(startPrice);
        buf.writeVarLong(durationMs);
    }

    public static SellAuctionPayload decode(FriendlyByteBuf buf) {
        return new SellAuctionPayload(buf.readVarLong(), buf.readVarLong());
    }

    /** 不正値は 3分 にフォールバック */
    public long validatedDuration() {
        for (long d : VALID) if (d == durationMs) return d;
        return DURATION_3MIN;
    }
}
