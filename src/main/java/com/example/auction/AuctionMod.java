package com.example.auction;

import com.example.auction.auction.AuctionTickHandler;
import com.example.auction.command.AuctionCommand;
import com.example.auction.command.MarketCommand;
import com.example.auction.event.PlayerLoginHandler;
import com.example.auction.market.MobBuyerScheduler;
import com.example.auction.network.ModNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(AuctionMod.MOD_ID)
public class AuctionMod {

    public static final String MOD_ID = "auctionmod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AuctionMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModNetwork.register();

        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.register(new AuctionTickHandler());
        MinecraftForge.EVENT_BUS.register(new PlayerLoginHandler());
        MinecraftForge.EVENT_BUS.register(new MobBuyerScheduler());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        MarketCommand.register(event.getDispatcher());
        AuctionCommand.register(event.getDispatcher());
        LOGGER.info("AuctionMod: /market /auction コマンド登録");
    }
}
