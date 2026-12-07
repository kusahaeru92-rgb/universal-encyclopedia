package com.custom.universalencyclopedia.client;

import com.custom.universalencyclopedia.UniversalEncyclopedia;
import com.custom.universalencyclopedia.compat.CuriosCompat;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public class ClientModEvents {
    public static final KeyMapping OPEN_ENCYCLOPEDIA_KEY = new KeyMapping(
            "key.universalencyclopedia.open",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "key.categories.universalencyclopedia"
    );

    @EventBusSubscriber(modid = UniversalEncyclopedia.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(OPEN_ENCYCLOPEDIA_KEY);
        }
    }

    @EventBusSubscriber(modid = UniversalEncyclopedia.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
    public static class GameBusEvents {
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            while (OPEN_ENCYCLOPEDIA_KEY.consumeClick()) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null && mc.screen == null) {
                    if (CuriosCompat.hasEncyclopedia(mc.player)) {
                        mc.setScreen(new EncyclopediaScreen());
                    } else {
                        mc.player.displayClientMessage(
                                Component.literal("§c[アイテム図鑑] §f図鑑を所持またはCuriosスロットに装備していません。"),
                                true
                        );
                    }
                }
            }
        }
    }
}