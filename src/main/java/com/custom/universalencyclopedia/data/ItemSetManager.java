package com.custom.universalencyclopedia.data;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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

        // セット1：ブレイズ関連素材 → ブレイズのスポーンエッグ
        list.add(new ItemSet(
                "set_blaze",
                "燃え盛る炎の魔物（仮）",
                List.of(
                        BuiltInRegistries.ITEM.getKey(Items.BLAZE_ROD),
                        BuiltInRegistries.ITEM.getKey(Items.BLAZE_POWDER),
                        BuiltInRegistries.ITEM.getKey(Items.MAGMA_CREAM)
                ),
                Items.BLAZE_SPAWN_EGG,
                1
        ));

        // セット2：クリーパー関連素材 → クリーパーのスポーンエッグ
        list.add(new ItemSet(
                "set_creeper",
                "静かなる爆発物（仮）",
                List.of(
                        BuiltInRegistries.ITEM.getKey(Items.GUNPOWDER),
                        BuiltInRegistries.ITEM.getKey(Items.TNT),
                        BuiltInRegistries.ITEM.getKey(Items.CREEPER_HEAD)
                ),
                Items.CREEPER_SPAWN_EGG,
                1
        ));

        // セット3：ヴィンディケーター・エヴォーカー関連 → ヴィンディケーターのスポーンエッグ
        list.add(new ItemSet(
                "set_illager",
                "森の洋館の襲撃者（仮）",
                List.of(
                        BuiltInRegistries.ITEM.getKey(Items.EMERALD),
                        BuiltInRegistries.ITEM.getKey(Items.IRON_AXE),
                        BuiltInRegistries.ITEM.getKey(Items.TOTEM_OF_UNDYING)
                ),
                Items.VINDICATOR_SPAWN_EGG,
                1
        ));

        // AE2導入時のみ自動で追加されるセット（隕石素材 → 工学プレス金型）
        Optional<Item> skyStone = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("ae2", "sky_stone_block"));
        Optional<Item> certus = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("ae2", "certus_quartz_crystal"));
        Optional<Item> chargedCertus = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("ae2", "charged_certus_quartz_crystal"));
        Optional<Item> engPress = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("ae2", "engineering_processor_press"));

        if (skyStone.isPresent() && certus.isPresent() && chargedCertus.isPresent() && engPress.isPresent()) {
            list.add(new ItemSet(
                    "set_ae2_meteor",
                    "隕石の古代技術（仮）",
                    List.of(
                            BuiltInRegistries.ITEM.getKey(skyStone.get()),
                            BuiltInRegistries.ITEM.getKey(certus.get()),
                            BuiltInRegistries.ITEM.getKey(chargedCertus.get())
                    ),
                    engPress.get(),
                    1
            ));
        }

        sets = List.copyOf(list);
        return sets;
    }
}