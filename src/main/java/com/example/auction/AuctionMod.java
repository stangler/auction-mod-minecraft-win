package com.example.auction;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(AuctionMod.MOD_ID)
public class AuctionMod {

    public static final String MOD_ID = "auctionmod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AuctionMod() {
        LOGGER.info("AuctionMod: loading");
    }
}
