package com.example.auction.command;

import com.example.auction.auction.AuctionSavedData;
import com.example.auction.data.MarketSavedData;
import com.example.auction.network.ModNetwork;
import com.example.auction.network.payload.OpenAuctionPayload;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public class AuctionCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("auction")

            // /auction open
            .then(Commands.literal("open")
                .executes(ctx -> {
                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer sp)) return 0;

                    ModNetwork.sendToPlayer(sp, new OpenAuctionPayload());

                    AuctionSavedData auctionData = AuctionSavedData.get(sp.serverLevel());
                    MarketSavedData  marketData  = MarketSavedData.get(sp.serverLevel());
                    ModNetwork.syncAuctionToPlayer(sp, auctionData, marketData);

                    return 1;
                })
            )
        );
    }
}
