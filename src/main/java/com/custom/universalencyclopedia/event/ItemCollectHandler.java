package com.custom.universalencyclopedia.event;

import com.custom.universalencyclopedia.UniversalEncyclopedia;
import com.custom.universalencyclopedia.data.EncyclopediaData;
import com.custom.universalencyclopedia.data.ItemSetManager;
import com.custom.universalencyclopedia.data.ItemSetManager.ItemSet;
import com.custom.universalencyclopedia.data.ModAttachments;
import com.custom.universalencyclopedia.data.ModCategoryManager;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = UniversalEncyclopedia.MODID)
public class ItemCollectHandler {

    private static final int[] COUNT_MILESTONES = {10, 25, 50, 100, 150, 200, 300, 500, 750, 1000};

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 10 != 0) {
            return;
        }

        EncyclopediaData currentData = player.getData(ModAttachments.ENCYCLOPEDIA_DATA);
        EncyclopediaData updatedData = currentData;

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
        }
    }

    private static EncyclopediaData tryRegisterStack(ServerPlayer player, ItemStack stack, EncyclopediaData data) {
        if (stack.isEmpty()) {
            return data;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (data.hasItem(id)) {
            return data;
        }

        EncyclopediaData nextData = data.withItem(id);
        ModCategoryManager.ensureInitialized();

        String modId = id.getNamespace();
        String modName = ModCategoryManager.getModDisplayName(modId);
        int modUnlocked = ModCategoryManager.getUnlockedCountForMod(modId, nextData);
        int modTotal = ModCategoryManager.getItemsForMod(modId).size();

        Component message = Component.literal("§6[図鑑登録] §f")
                .append(stack.getHoverName())
                .append(Component.literal(String.format(" §7[%s: %d / %d種]", modName, modUnlocked, modTotal)));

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
                    ItemStack bonus = milestone >= 100
                            ? new ItemStack(Items.GOLDEN_APPLE, 1)
                            : new ItemStack(Items.EXPERIENCE_BOTTLE, 2);

                    player.giveExperiencePoints(xp);
                    giveOrDrop(player, bonus);

                    player.displayClientMessage(Component.literal(
                            String.format("§a★ [登録数報酬（仮）] §e%s §fの登録数が §b%d種 §fに到達！報酬を獲得！", modName, milestone)
                    ), false);
                    player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
                }
            }
        }
        return result;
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
                String.format("§6§l👑 [コンプリート報酬（仮）] §e%s §fの図鑑を100%%達成しました！特別報酬を獲得！", modName)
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
                        String.format("§d§l✦ [セット報酬達成（仮）] §f『§e%s§f』を揃えました！レア報酬を獲得！", set.title())
                ), false);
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
                    ModCategoryManager.ensureInitialized();

                    player.displayClientMessage(Component.literal("§e=== 汎用図鑑 Mod別登録状況（仮） ==="), false);
                    for (String modId : ModCategoryManager.getAllModIds()) {
                        int modTotal = ModCategoryManager.getItemsForMod(modId).size();
                        int modUnlocked = ModCategoryManager.getUnlockedCountForMod(modId, data);
                        String modName = ModCategoryManager.getModDisplayName(modId);
                        String crown = (modTotal > 0 && modUnlocked >= modTotal) ? " §6👑" : "";

                        player.displayClientMessage(Component.literal(
                                String.format("§b・%s§f: %d / %d種%s", modName, modUnlocked, modTotal, crown)
                        ), false);
                    }

                    player.displayClientMessage(Component.literal("§d=== セット報酬進捗（仮） ==="), false);
                    for (ItemSet set : ItemSetManager.getSets()) {
                        int have = 0;
                        for (ResourceLocation req : set.requiredItems()) {
                            if (data.hasItem(req)) have++;
                        }
                        int reqTotal = set.requiredItems().size();
                        String status = have >= reqTotal ? "§a[達成!]" : String.format("§7(%d/%d)", have, reqTotal);
                        player.displayClientMessage(Component.literal(
                                String.format("§f・%s %s", set.title(), status)
                        ), false);
                    }
                    return 1;
                })
        );
    }
}