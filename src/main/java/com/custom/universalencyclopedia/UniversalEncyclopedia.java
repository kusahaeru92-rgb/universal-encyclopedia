package com.custom.universalencyclopedia;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(UniversalEncyclopedia.MODID)
public class UniversalEncyclopedia {
    public static final String MODID = "universalencyclopedia";
    private static final Logger LOGGER = LogUtils.getLogger();

    public UniversalEncyclopedia(IEventBus modEventBus) {
        LOGGER.info("Universal Encyclopedia Mod loaded!");
    }
}
