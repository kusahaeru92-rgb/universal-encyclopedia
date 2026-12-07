package com.custom.universalencyclopedia;

import com.custom.universalencyclopedia.data.ModAttachments;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(UniversalEncyclopedia.MODID)
public class UniversalEncyclopedia {
    public static final String MODID = "universalencyclopedia";
    private static final Logger LOGGER = LogUtils.getLogger();

    public UniversalEncyclopedia(IEventBus modEventBus) {
        ModAttachments.register(modEventBus);
        LOGGER.info("Universal Encyclopedia Mod loaded!");
    }
}