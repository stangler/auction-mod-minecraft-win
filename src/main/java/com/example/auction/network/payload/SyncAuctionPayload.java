package com.example.auction.network.payload;

import com.example.auction.auction.AuctionListing;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** S→C: オークション出品一覧の同期 */
public record SyncAuctionPayload(List<AuctionDto> listings, long balance) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(listings.size());
        for (AuctionDto dto : listings) dto.encode(buf);
        buf.writeLong(balance);
    }

    public static SyncAuctionPayload decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<AuctionDto> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) list.add(AuctionDto.decode(buf));
        return new SyncAuctionPayload(list, buf.readLong());
    }

    public record BidHistoryEntry(String bidderName, long amount, long timestampMs) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeUtf(bidderName);
            buf.writeLong(amount);
            buf.writeLong(timestampMs);
        }
        public static BidHistoryEntry decode(FriendlyByteBuf buf) {
            return new BidHistoryEntry(buf.readUtf(), buf.readLong(), buf.readLong());
        }
    }

    public record AuctionDto(
        UUID listingId,
        String sellerName,
        String itemName,
        int itemCount,
        long startPrice,
        long currentBid,
        String topBidderName,
        long endTimeMs,
        List<BidHistoryEntry> bidHistory,
        String itemId,
        long durationMs
    ) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeUUID(listingId);
            buf.writeUtf(sellerName);
            buf.writeUtf(itemName);
            buf.writeVarInt(itemCount);
            buf.writeLong(startPrice);
            buf.writeLong(currentBid);
            buf.writeUtf(topBidderName);
            buf.writeLong(endTimeMs);
            buf.writeVarInt(bidHistory.size());
            for (BidHistoryEntry e : bidHistory) e.encode(buf);
            buf.writeUtf(itemId);
            buf.writeLong(durationMs);
        }

        public static AuctionDto decode(FriendlyByteBuf buf) {
            UUID   listingId     = buf.readUUID();
            String sellerName    = buf.readUtf();
            String itemName      = buf.readUtf();
            int    itemCount     = buf.readVarInt();
            long   startPrice    = buf.readLong();
            long   currentBid    = buf.readLong();
            String topBidderName = buf.readUtf();
            long   endTimeMs     = buf.readLong();
            int histSize = buf.readVarInt();
            List<BidHistoryEntry> history = new ArrayList<>(histSize);
            for (int i = 0; i < histSize; i++) history.add(BidHistoryEntry.decode(buf));
            String itemId = buf.readUtf();
            long durationMs = buf.readLong();
            return new AuctionDto(listingId, sellerName, itemName, itemCount,
                startPrice, currentBid, topBidderName, endTimeMs, history, itemId, durationMs);
        }

        public static AuctionDto from(AuctionListing listing) {
            List<BidHistoryEntry> history = new ArrayList<>(listing.bidHistory.size());
            for (AuctionListing.BidEntry e : listing.bidHistory) {
                history.add(new BidHistoryEntry(e.bidderName(), e.amount(), e.timestampMs()));
            }
            String itemId = BuiltInRegistries.ITEM.getKey(listing.stack.getItem()).toString();
            return new AuctionDto(
                listing.id, listing.sellerName,
                listing.stack.getHoverName().getString(),
                listing.stack.getCount(),
                listing.startPrice, listing.currentBid, listing.topBidderName,
                listing.endTimeMs, history, itemId, listing.durationMs
            );
        }

        public long remainingSecs() {
            return Math.max(0, (endTimeMs - System.currentTimeMillis()) / 1000);
        }

        public long minimumBid() {
            return currentBid > 0 ? currentBid + 1 : startPrice;
        }
    }
}
