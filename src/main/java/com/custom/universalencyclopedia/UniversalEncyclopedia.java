package com.custom.universalencyclopedia;

import com.custom.universalencyclopedia.data.ModAttachments;
import com.custom.universalencyclopedia.network.SyncEncyclopediaPayload;
import com.custom.universalencyclopedia.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

@Mod(UniversalEncyclopedia.MODID)
public class UniversalEncyclopedia {
    public static final String MODID = "universalencyclopedia";
    private static final Logger LOGGER = LogUtils.getLogger();

    public UniversalEncyclopedia(IEventBus modEventBus) {
        ModAttachments.register(modEventBus);
        ModItems.register(modEventBus);
        modEventBus.addListener(this::registerPayloads);
        LOGGER.info("Universal Encyclopedia Mod loaded!");
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(
                SyncEncyclopediaPayload.TYPE,
                SyncEncyclopediaPayload.STREAM_CODEC,
                SyncEncyclopediaPayload::handle
        );
    }
}