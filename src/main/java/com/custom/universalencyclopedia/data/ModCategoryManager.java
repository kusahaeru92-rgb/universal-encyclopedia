package com.custom.universalencyclopedia.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.GameMasterBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ModCategoryManager {
    private static Map<String, List<ResourceLocation>> allItemsByMod = null;
    private static Map<String, List<ResourceLocation>> completableItemsByMod = null;

    public static synchronized void ensureInitialized(FeatureFlagSet features, HolderLookup.Provider registries) {
        if (allItemsByMod != null) {
            return;
        }
        Set<ResourceLocation> collected = new LinkedHashSet<>();

        if (features != null && registries != null) {
            try {
                CreativeModeTabs.tryRebuildTabContents(features, false, registries);
                for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
                    if (tab.getType() != CreativeModeTab.Type.CATEGORY) {
                        continue;
                    }
                    for (ItemStack stack : tab.getDisplayItems()) {
                        if (!stack.isEmpty() && isAllowedItem(stack.getItem())) {
                            collected.add(BuiltInRegistries.ITEM.getKey(stack.getItem()));
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        if (collected.isEmpty()) {
            for (Item item : BuiltInRegistries.ITEM) {
                if (isAllowedItem(item)) {
                    collected.add(BuiltInRegistries.ITEM.getKey(item));
                }
            }
        }

        buildMaps(collected);
    }

    public static synchronized void ensureInitialized() {
        if (allItemsByMod != null) {
            return;
        }
        Set<ResourceLocation> collected = new LinkedHashSet<>();
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            if (tab.getType() != CreativeModeTab.Type.CATEGORY) {
                continue;
            }
            for (ItemStack stack : tab.getDisplayItems()) {
                if (!stack.isEmpty() && isAllowedItem(stack.getItem())) {
                    collected.add(BuiltInRegistries.ITEM.getKey(stack.getItem()));
                }
            }
        }
        if (collected.isEmpty()) {
            for (Item item : BuiltInRegistries.ITEM) {
                if (isAllowedItem(item)) {
                    collected.add(BuiltInRegistries.ITEM.getKey(item));
                }
            }
        }
        buildMaps(collected);
    }

    private static void buildMaps(Set<ResourceLocation> collected) {
        Map<String, List<ResourceLocation>> tempAll = new LinkedHashMap<>();
        Map<String, List<ResourceLocation>> tempCompletable = new LinkedHashMap<>();

        for (ResourceLocation id : collected) {
            String modId = id.getNamespace();
            tempAll.computeIfAbsent(modId, k -> new ArrayList<>()).add(id);
            if (!isSpawnEgg(id)) {
                tempCompletable.computeIfAbsent(modId, k -> new ArrayList<>()).add(id);
            }
        }

        List<String> sortedModIds = new ArrayList<>(tempAll.keySet());
        sortedModIds.sort((a, b) -> {
            if ("minecraft".equals(a)) return -1;
            if ("minecraft".equals(b)) return 1;
            return a.compareTo(b);
        });

        Map<String, List<ResourceLocation>> orderedAll = new LinkedHashMap<>();
        Map<String, List<ResourceLocation>> orderedComp = new LinkedHashMap<>();
        for (String modId : sortedModIds) {
            orderedAll.put(modId, Collections.unmodifiableList(tempAll.get(modId)));
            orderedComp.put(modId, Collections.unmodifiableList(tempCompletable.getOrDefault(modId, List.of())));
        }

        allItemsByMod = Collections.unmodifiableMap(orderedAll);
        completableItemsByMod = Collections.unmodifiableMap(orderedComp);
    }

    public static boolean isAllowedItem(Item item) {
        if (item == null || item == Items.AIR) {
            return false;
        }
        if (item instanceof GameMasterBlockItem) {
            return false;
        }
        if (item == Items.BARRIER || item == Items.LIGHT || item == Items.DEBUG_STICK
                || item == Items.KNOWLEDGE_BOOK || item == Items.COMMAND_BLOCK_MINECART
                || item == Items.STRUCTURE_VOID) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if ("ae2".equals(id.getNamespace()) && "facade".equals(id.getPath())) {
            return false;
        }
        return true;
    }

    public static boolean isSpawnEgg(ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item instanceof SpawnEggItem) {
            return true;
        }
        String path = id.getPath();
        return path.endsWith("_spawn_egg") || path.startsWith("spawn_egg_");
    }

    public static List<String> getAllModIds() {
        ensureInitialized();
        return new ArrayList<>(allItemsByMod.keySet());
    }

    public static List<ResourceLocation> getItemsForMod(String modId) {
        ensureInitialized();
        return allItemsByMod.getOrDefault(modId, List.of());
    }

    public static List<ResourceLocation> getCompletableItemsForMod(String modId) {
        ensureInitialized();
        return completableItemsByMod.getOrDefault(modId, List.of());
    }

    public static int getUnlockedCompletableCountForMod(String modId, EncyclopediaData data) {
        List<ResourceLocation> modItems = getCompletableItemsForMod(modId);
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