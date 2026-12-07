package com.custom.universalencyclopedia.data;

import com.custom.universalencyclopedia.UniversalEncyclopedia;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, UniversalEncyclopedia.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<EncyclopediaData>> ENCYCLOPEDIA_DATA =
            ATTACHMENT_TYPES.register("encyclopedia_data", () ->
                    AttachmentType.builder(() -> EncyclopediaData.EMPTY)
                            .serialize(EncyclopediaData.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}