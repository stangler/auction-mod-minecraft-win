package com.example.auction;

import com.example.auction.network.ModNetwork;
import com.mojang.logging.LogUtils;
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
    }
}
