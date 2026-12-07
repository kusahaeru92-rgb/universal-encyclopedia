package com.custom.universalencyclopedia.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record EncyclopediaData(Set<ResourceLocation> unlockedItems, Set<String> claimedRewards) {
    public static final EncyclopediaData EMPTY = new EncyclopediaData(Set.of(), Set.of());

    public static final Codec<EncyclopediaData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().fieldOf("unlocked_items").forGetter(d -> List.copyOf(d.unlockedItems)),
            Codec.STRING.listOf().fieldOf("claimed_rewards").forGetter(d -> List.copyOf(d.claimedRewards))
    ).apply(instance, (items, rewards) -> new EncyclopediaData(Set.copyOf(items), Set.copyOf(rewards))));

    public boolean hasItem(ResourceLocation id) {
        return unlockedItems.contains(id);
    }

    public EncyclopediaData withItem(ResourceLocation id) {
        if (unlockedItems.contains(id)) {
            return this;
        }
        Set<ResourceLocation> next = new HashSet<>(unlockedItems);
        next.add(id);
        return new EncyclopediaData(Collections.unmodifiableSet(next), claimedRewards);
    }

    public boolean hasReward(String rewardKey) {
        return claimedRewards.contains(rewardKey);
    }

    public EncyclopediaData withReward(String rewardKey) {
        if (claimedRewards.contains(rewardKey)) {
            return this;
        }
        Set<String> next = new HashSet<>(claimedRewards);
        next.add(rewardKey);
        return new EncyclopediaData(unlockedItems, Collections.unmodifiableSet(next));
    }

    public int count() {
        return unlockedItems.size();
    }
}