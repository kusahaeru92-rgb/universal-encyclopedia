package com.custom.universalencyclopedia.data;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class ItemSetManager {

    public record ItemSet(
            String id,
            String title,
            List<ResourceLocation> requiredItems,
            Item rewardItem,
            int rewardCount
    ) {
        public boolean isCompleted(EncyclopediaData data) {
            for (ResourceLocation req : requiredItems) {
                if (!data.hasItem(req)) {
                    return false;
                }
            }
            return true;
        }
    }

    private static List<ItemSet> sets = null;

    public static synchronized List<ItemSet> getSets() {
        if (sets != null) {
            return sets;
        }
        List<ItemSet> list = new ArrayList<>();

        // 仮セット1（報酬：エンチャントされた金のリンゴ）
        list.add(new ItemSet(
                "set_gems",
                "宝石コレクション（仮）",
                List.of(
                        BuiltInRegistries.ITEM.getKey(Items.DIAMOND),
                        BuiltInRegistries.ITEM.getKey(Items.EMERALD),
                        BuiltInRegistries.ITEM.getKey(Items.AMETHYST_SHARD)
                ),
                Items.ENCHANTED_GOLDEN_APPLE,
                1
        ));

        // 仮セット2（報酬：ネザースター）
        list.add(new ItemSet(
                "set_nether",
                "ネザー素材コレクション（仮）",
                List.of(
                        BuiltInRegistries.ITEM.getKey(Items.BLAZE_ROD),
                        BuiltInRegistries.ITEM.getKey(Items.GHAST_TEAR),
                        BuiltInRegistries.ITEM.getKey(Items.NETHERITE_INGOT)
                ),
                Items.NETHER_STAR,
                1
        ));

        // 仮セット3（報酬：ヘビーコア）
        list.add(new ItemSet(
                "set_adventure",
                "レア秘宝コレクション（仮）",
                List.of(
                        BuiltInRegistries.ITEM.getKey(Items.TOTEM_OF_UNDYING),
                        BuiltInRegistries.ITEM.getKey(Items.ELYTRA),
                        BuiltInRegistries.ITEM.getKey(Items.HEART_OF_THE_SEA)
                ),
                Items.HEAVY_CORE,
                1
        ));

        sets = List.copyOf(list);
        return sets;
    }
}