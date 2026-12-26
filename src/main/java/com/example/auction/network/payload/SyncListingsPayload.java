package com.example.auction.network.payload;

import com.example.auction.market.MarketListing;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** S→C: フリマ出品一覧の同期 */
public record SyncListingsPayload(List<ListingDto> listings, long balance) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(listings.size());
        for (ListingDto dto : listings) dto.encode(buf);
        buf.writeLong(balance);
    }

    public static SyncListingsPayload decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<ListingDto> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) list.add(ListingDto.decode(buf));
        return new SyncListingsPayload(list, buf.readLong());
    }

    public record ListingDto(UUID listingId, String sellerName, String itemName,
                             int itemCount, long price, String itemId) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeUUID(listingId);
            buf.writeUtf(sellerName);
            buf.writeUtf(itemName);
            buf.writeVarInt(itemCount);
            buf.writeLong(price);
            buf.writeUtf(itemId);
        }

        public static ListingDto decode(FriendlyByteBuf buf) {
            return new ListingDto(
                buf.readUUID(), buf.readUtf(), buf.readUtf(),
                buf.readVarInt(), buf.readLong(), buf.readUtf());
        }

        public static ListingDto from(MarketListing listing) {
            String itemId = BuiltInRegistries.ITEM
                .getKey(listing.getItemStack().getItem()).toString();
            return new ListingDto(
                listing.getListingId(),
                listing.getSellerName(),
                listing.getItemStack().getHoverName().getString(),
                listing.getItemStack().getCount(),
                listing.getPrice(),
                itemId);
        }
    }
}
