package com.custom.universalencyclopedia.event;

import com.custom.universalencyclopedia.UniversalEncyclopedia;
import com.custom.universalencyclopedia.compat.CuriosCompat;
import com.custom.universalencyclopedia.data.EncyclopediaData;
import com.custom.universalencyclopedia.data.ItemSetManager;
import com.custom.universalencyclopedia.data.ItemSetManager.ItemSet;
import com.custom.universalencyclopedia.data.ModAttachments;
import com.custom.universalencyclopedia.data.ModCategoryManager;
import com.custom.universalencyclopedia.network.SyncEncyclopediaPayload;
import com.custom.universalencyclopedia.registry.ModItems;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = UniversalEncyclopedia.MODID)
public class ItemCollectHandler {

    private static final int[] COUNT_MILESTONES = {10, 25, 50, 100, 150, 200, 300, 500, 750, 1000};
    private static final ResourceLocation SPEED_BONUS_ID =
            ResourceLocation.fromNamespaceAndPath(UniversalEncyclopedia.MODID, "curio_speed_bonus");
    private static final ResourceLocation LUCK_BONUS_ID =
            ResourceLocation.fromNamespaceAndPath(UniversalEncyclopedia.MODID, "curio_luck_bonus");

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModCategoryManager.ensureInitialized(player.serverLevel().enabledFeatures(), player.serverLevel().registryAccess());
            EncyclopediaData data = player.getData(ModAttachments.ENCYCLOPEDIA_DATA);
            if (!data.hasReward("starter_book")) {
                data = data.withReward("starter_book");
                player.setData(ModAttachments.ENCYCLOPEDIA_DATA, data);

                ItemStack book = new ItemStack(ModItems.ENCYCLOPEDIA.get());
                if (!CuriosCompat.tryEquipToCuriosSlot(player, book)) {
                    giveOrDrop(player, book);
                }
            }
            PacketDistributor.sendToPlayer(player, new SyncEncyclopediaPayload(data));
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            EncyclopediaData data = player.getData(ModAttachments.ENCYCLOPEDIA_DATA);
            PacketDistributor.sendToPlayer(player, new SyncEncyclopediaPayload(data));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            updateCurioPassives(player);
        }
        if (player.tickCount % 10 != 0) {
            return;
        }

        ModCategoryManager.ensureInitialized(player.serverLevel().enabledFeatures(), player.serverLevel().registryAccess());
        EncyclopediaData currentData = player.getData(ModAttachments.ENCYCLOPEDIA_DATA);
        EncyclopediaData updatedData = currentData;

        // プレイヤーのインベントリに入ったアイテムのみ判定（MEターミナル等は対象外）
        for (ItemStack stack : player.getInventory().items) {
            updatedData = tryRegisterStack(player, stack, updatedData);
        }
        for (ItemStack stack : player.getInventory().armor) {
            updatedData = tryRegisterStack(player, stack, updatedData);
        }
        for (ItemStack stack : player.getInventory().offhand) {
            updatedData = tryRegisterStack(player, stack, updatedData);
        }

        if (updatedData != currentData) {
            player.setData(ModAttachments.ENCYCLOPEDIA_DATA, updatedData);
            PacketDistributor.sendToPlayer(player, new SyncEncyclopediaPayload(updatedData));
        }
    }

    private static void updateCurioPassives(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance luck = player.getAttribute(Attributes.LUCK);
        if (speed == null || luck == null) {
            return;
        }

        speed.removeModifier(SPEED_BONUS_ID);
        luck.removeModifier(LUCK_BONUS_ID);

        if (!CuriosCompat.isEquippedInCurios(player)) {
            return;
        }

        EncyclopediaData data = player.getData(ModAttachments.ENCYCLOPEDIA_DATA);
        int completedMods = 0;
        for (String modId : ModCategoryManager.getAllModIds()) {
            int total = ModCategoryManager.getCompletableItemsForMod(modId).size();
            int unlocked = ModCategoryManager.getUnlockedCompletableCountForMod(modId, data);
            if (total > 0 && unlocked >= total) {
                completedMods++;
            }
        }

        if (completedMods > 0) {
            speed.addTransientModifier(new AttributeModifier(
                    SPEED_BONUS_ID, 0.005 * completedMods, AttributeModifier.Operation.ADD_VALUE
            ));
            luck.addTransientModifier(new AttributeModifier(
                    LUCK_BONUS_ID, 1.0 * completedMods, AttributeModifier.Operation.ADD_VALUE
            ));
        }
    }

    private static EncyclopediaData tryRegisterStack(ServerPlayer player, ItemStack stack, EncyclopediaData data) {
        if (stack.isEmpty() || !ModCategoryManager.isAllowedItem(stack.getItem())) {
            return data;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (data.hasItem(id)) {
            return data;
        }

        EncyclopediaData nextData = data.withItem(id);

        String modId = id.getNamespace();
        String modName = ModCategoryManager.getModDisplayName(modId);
        int modUnlocked = ModCategoryManager.getUnlockedCompletableCountForMod(modId, nextData);
        int modTotal = ModCategoryManager.getCompletableItemsForMod(modId).size();

        Component message = Component.literal("§6[アイテム図鑑] §f")
                .append(stack.getHoverName())
                .append(Component.literal(String.format(" §7を登録 [%s: %d / %d種]", modName, modUnlocked, modTotal)));

        player.displayClientMessage(message, false);
        player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 1.2F);

        nextData = checkModCountRewards(player, modId, modName, modUnlocked, nextData);
        nextData = checkModCompleteReward(player, modId, modName, modUnlocked, modTotal, nextData);
        nextData = checkItemSets(player, nextData);

        return nextData;
    }

    private static EncyclopediaData checkModCountRewards(ServerPlayer player, String modId, String modName,
                                                         int unlocked, EncyclopediaData data) {
        EncyclopediaData result = data;
        for (int milestone : COUNT_MILESTONES) {
            if (unlocked >= milestone) {
                String key = "count:" + modId + ":" + milestone;
                if (!result.hasReward(key)) {
                    result = result.withReward(key);
                    int xp = milestone * 3;
                    player.giveExperiencePoints(xp);

                    ItemStack randomReward = pickRandomModReward(player.getRandom(), modId, result);
                    if (!randomReward.isEmpty()) {
                        giveOrDrop(player, randomReward);
                        player.displayClientMessage(Component.literal(
                                String.format("§a★ [登録数報酬（仮）] §e%s §fが §b%d種 §f到達！報酬: ", modName, milestone)
                        ).append(randomReward.getHoverName()), false);
                    } else {
                        player.displayClientMessage(Component.literal(
                                String.format("§a★ [登録数報酬（仮）] §e%s §fが §b%d種 §f到達！経験値を獲得！", modName, milestone)
                        ), false);
                    }
                    player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
                }
            }
        }
        return result;
    }

    private static ItemStack pickRandomModReward(RandomSource random, String modId, EncyclopediaData data) {
        List<ResourceLocation> candidates = ModCategoryManager.getCompletableItemsForMod(modId);
        if (candidates.isEmpty()) {
            return ItemStack.EMPTY;
        }
        List<ResourceLocation> uncollected = new ArrayList<>();
        for (ResourceLocation id : candidates) {
            if (!data.hasItem(id)) {
                uncollected.add(id);
            }
        }
        List<ResourceLocation> pool = uncollected.isEmpty() ? candidates : uncollected;
        ResourceLocation chosenId = pool.get(random.nextInt(pool.size()));
        Item chosenItem = BuiltInRegistries.ITEM.get(chosenId);
        return new ItemStack(chosenItem, 1);
    }

    private static EncyclopediaData checkModCompleteReward(ServerPlayer player, String modId, String modName,
                                                           int unlocked, int total, EncyclopediaData data) {
        if (total <= 0 || unlocked < total) {
            return data;
        }
        String key = "complete:" + modId;
        if (data.hasReward(key)) {
            return data;
        }
        EncyclopediaData result = data.withReward(key);
        player.giveExperiencePoints(1500);
        giveOrDrop(player, new ItemStack(Items.NETHER_STAR, 1));
        giveOrDrop(player, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));

        player.displayClientMessage(Component.literal(
                String.format("§6§l👑 [コンプリート報酬（仮）] §e%s §fのアイテム図鑑を100%%達成！特別報酬を獲得！", modName)
        ), false);
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        return result;
    }

    private static EncyclopediaData checkItemSets(ServerPlayer player, EncyclopediaData data) {
        EncyclopediaData result = data;
        for (ItemSet set : ItemSetManager.getSets()) {
            String key = "set:" + set.id();
            if (!result.hasReward(key) && set.isCompleted(result)) {
                result = result.withReward(key);
                ItemStack reward = new ItemStack(set.rewardItem(), set.rewardCount());
                giveOrDrop(player, reward);

                player.displayClientMessage(Component.literal(
                        String.format("§d§l✦ [セット報酬達成（仮）] §f『§e%s§f』を達成！報酬: ", set.title())
                ).append(reward.getHoverName()), false);
                player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9F, 1.1F);
            }
        }
        return result;
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("zukan")
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    EncyclopediaData data = player.getData(ModAttachments.ENCYCLOPEDIA_DATA);
                    ModCategoryManager.ensureInitialized(player.serverLevel().enabledFeatures(), player.serverLevel().registryAccess());

                    player.displayClientMessage(Component.literal("§e=== アイテム図鑑 Mod別登録状況 ==="), false);
                    for (String modId : ModCategoryManager.getAllModIds()) {
                        int modTotal = ModCategoryManager.getCompletableItemsForMod(modId).size();
                        int modUnlocked = ModCategoryManager.getUnlockedCompletableCountForMod(modId, data);
                        String modName = ModCategoryManager.getModDisplayName(modId);
                        String crown = (modTotal > 0 && modUnlocked >= modTotal) ? " §6👑" : "";

                        player.displayClientMessage(Component.literal(
                                String.format("§b・%s§f: %d / %d種%s", modName, modUnlocked, modTotal, crown)
                        ), false);
                    }
                    return 1;
                })
        );
    }
}