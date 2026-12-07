package com.custom.universalencyclopedia.data;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ModCategoryManager {
    private static Map<String, List<ResourceLocation>> itemsByMod = null;

    public static synchronized void ensureInitialized() {
        if (itemsByMod != null) {
            return;
        }
        Map<String, List<ResourceLocation>> tempMap = new LinkedHashMap<>();

        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            tempMap.computeIfAbsent(id.getNamespace(), k -> new ArrayList<>()).add(id);
        }

        List<String> sortedModIds = new ArrayList<>(tempMap.keySet());
        sortedModIds.sort((a, b) -> {
            if ("minecraft".equals(a)) return -1;
            if ("minecraft".equals(b)) return 1;
            return a.compareTo(b);
        });

        Map<String, List<ResourceLocation>> orderedMap = new LinkedHashMap<>();
        for (String modId : sortedModIds) {
            orderedMap.put(modId, Collections.unmodifiableList(tempMap.get(modId)));
        }

        itemsByMod = Collections.unmodifiableMap(orderedMap);
    }

    public static List<String> getAllModIds() {
        ensureInitialized();
        return new ArrayList<>(itemsByMod.keySet());
    }

    public static List<ResourceLocation> getItemsForMod(String modId) {
        ensureInitialized();
        return itemsByMod.getOrDefault(modId, List.of());
    }

    public static int getUnlockedCountForMod(String modId, EncyclopediaData data) {
        List<ResourceLocation> modItems = getItemsForMod(modId);
        int count = 0;
        for (ResourceLocation id : modItems) {
            if (data.hasItem(id)) {
                count++;
            }
        }
        return count;
    }

    public static String getModDisplayName(String modId) {
        if ("minecraft".equals(modId)) {
            return "Minecraft";
        }
        return ModList.get().getModContainerById(modId)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(modId);
    }
}