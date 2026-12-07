package com.custom.universalencyclopedia.client;

import com.custom.universalencyclopedia.data.EncyclopediaData;
import com.custom.universalencyclopedia.data.ModAttachments;
import com.custom.universalencyclopedia.data.ModCategoryManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.List;

public class ClientHooks {
    public static void openEncyclopediaScreen() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientOnly.openScreen();
        }
    }

    public static void appendEncyclopediaTooltip(List<Component> tooltip) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientOnly.appendTooltip(tooltip);
        }
    }

    private static class ClientOnly {
        private static void openScreen() {
            Minecraft.getInstance().setScreen(new EncyclopediaScreen());
        }

        private static void appendTooltip(List<Component> tooltip) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            EncyclopediaData data = mc.player.getData(ModAttachments.ENCYCLOPEDIA_DATA);
            int completedMods = 0;
            for (String modId : ModCategoryManager.getAllModIds()) {
                int total = ModCategoryManager.getCompletableItemsForMod(modId).size();
                int unlocked = ModCategoryManager.getUnlockedCompletableCountForMod(modId, data);
                if (total > 0 && unlocked >= total) {
                    completedMods++;
                }
            }
            tooltip.add(Component.literal("§7総登録アイテム数: §e" + data.count() + "種"));
            tooltip.add(Component.literal("§7コンプリートMod数: §6" + completedMods + "個"));
            tooltip.add(Component.literal("§8Curiosスロット装備中なら [Z] キーで起動"));
        }
    }
}