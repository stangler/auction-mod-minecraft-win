package com.example.auction.auction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AuctionListing {

    public final UUID id;
    public final UUID sellerUUID;
    public final String sellerName;
    public final ItemStack stack;
    public final long startPrice;
    public final long durationMs;   // 出品時に指定した期間（ms）
    public final long endTimeMs;

    public long currentBid;
    public String topBidderName;
    public final List<BidEntry> bidHistory;

    public record BidEntry(String bidderName, long amount, long timestampMs) {
        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("bidder", bidderName);
            t.putLong("amount", amount);
            t.putLong("ts", timestampMs);
            return t;
        }
        public static BidEntry load(CompoundTag t) {
            return new BidEntry(t.getString("bidder"), t.getLong("amount"), t.getLong("ts"));
        }
    }

    // 新規作成
    public AuctionListing(UUID sellerUUID, String sellerName, ItemStack stack,
                          long startPrice, long durationMs) {
        this.id            = UUID.randomUUID();
        this.sellerUUID    = sellerUUID;
        this.sellerName    = sellerName;
        this.stack         = stack.copy();
        this.startPrice    = startPrice;
        this.durationMs    = durationMs;
        this.endTimeMs     = System.currentTimeMillis() + durationMs;
        this.currentBid    = 0L;
        this.topBidderName = "";
        this.bidHistory    = new ArrayList<>();
    }

    // NBTロード用
    public AuctionListing(UUID id, UUID sellerUUID, String sellerName, ItemStack stack,
                          long startPrice, long durationMs, long endTimeMs,
                          long currentBid, String topBidderName,
                          List<BidEntry> bidHistory) {
        this.id             = id;
        this.sellerUUID     = sellerUUID;
        this.sellerName     = sellerName;
        this.stack          = stack;
        this.startPrice     = startPrice;
        this.durationMs     = durationMs;
        this.endTimeMs      = endTimeMs;
        this.currentBid     = currentBid;
        this.topBidderName  = topBidderName;
        this.bidHistory     = bidHistory;
    }

    /** 入札。最低額 = currentBid+1（未入札時はstartPrice）。失敗時false。 */
    public boolean placeBid(String bidderName, long amount) {
        long minimum = currentBid > 0 ? currentBid + 1 : startPrice;
        if (amount < minimum) return false;
        currentBid     = amount;
        topBidderName  = bidderName;
        bidHistory.add(new BidEntry(bidderName, amount, System.currentTimeMillis()));
        return true;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= endTimeMs;
    }

    public boolean hasBid() {
        return currentBid > 0;
    }

    // ── NBT ──────────────────────────────────────────

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("id",         id.toString());
        t.putString("sellerUUID", sellerUUID.toString());
        t.putString("sellerName", sellerName);
        t.put("item",             stack.save(new CompoundTag()));
        t.putLong("startPrice",   startPrice);
        t.putLong("durationMs",   durationMs);
        t.putLong("endTimeMs",    endTimeMs);
        t.putLong("currentBid",   currentBid);
        t.putString("topBidder",  topBidderName);

        ListTag history = new ListTag();
        for (BidEntry entry : bidHistory) {
            history.add(entry.save());
        }
        t.put("bidHistory", history);
        return t;
    }

    public static AuctionListing load(CompoundTag t) {
        ListTag history = t.getList("bidHistory", Tag.TAG_COMPOUND);
        List<BidEntry> entries = new ArrayList<>(history.size());
        for (int i = 0; i < history.size(); i++) {
            entries.add(BidEntry.load(history.getCompound(i)));
        }
        return new AuctionListing(
            UUID.fromString(t.getString("id")),
            UUID.fromString(t.getString("sellerUUID")),
            t.getString("sellerName"),
            ItemStack.of(t.getCompound("item")),
            t.getLong("startPrice"),
            t.getLong("durationMs"),
            t.getLong("endTimeMs"),
            t.getLong("currentBid"),
            t.getString("topBidder"),
            entries);
    }
}
