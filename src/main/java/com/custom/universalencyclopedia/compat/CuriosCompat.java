package com.custom.universalencyclopedia.compat;

import com.custom.universalencyclopedia.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.Optional;

public class CuriosCompat {

    public static boolean isEquippedInCurios(LivingEntity entity) {
        try {
            Class<?> curiosApiClass = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Method getCuriosInventory = curiosApiClass.getMethod("getCuriosInventory", LivingEntity.class);
            Optional<?> invOpt = (Optional<?>) getCuriosInventory.invoke(null, entity);
            if (invOpt.isPresent()) {
                Object handler = invOpt.get();
                Method findFirstCurio = handler.getClass().getMethod("findFirstCurio", Item.class);
                Optional<?> slotResult = (Optional<?>) findFirstCurio.invoke(handler, ModItems.ENCYCLOPEDIA.get());
                return slotResult.isPresent();
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean hasEncyclopedia(Player player) {
        if (isEquippedInCurios(player)) {
            return true;
        }
        Item target = ModItems.ENCYCLOPEDIA.get();
        if (player.getOffhandItem().is(target)) {
            return true;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(target)) {
                return true;
            }
        }
        return false;
    }

    public static boolean tryEquipToCuriosSlot(LivingEntity entity, ItemStack stack) {
        try {
            Class<?> curiosApiClass = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Method getCuriosInventory = curiosApiClass.getMethod("getCuriosInventory", LivingEntity.class);
            Optional<?> invOpt = (Optional<?>) getCuriosInventory.invoke(null, entity);
            if (invOpt.isPresent()) {
                Object handler = invOpt.get();
                Method getStacksHandler = handler.getClass().getMethod("getStacksHandler", String.class);
                Optional<?> stacksHandlerOpt = (Optional<?>) getStacksHandler.invoke(handler, "encyclopedia");
                if (stacksHandlerOpt.isPresent()) {
                    Object stacksHandler = stacksHandlerOpt.get();
                    Method getStacks = stacksHandler.getClass().getMethod("getStacks");
                    Object dynamicStacks = getStacks.invoke(stacksHandler);
                    Method getSlots = dynamicStacks.getClass().getMethod("getSlots");
                    int slots = (int) getSlots.invoke(dynamicStacks);
                    Method getStackInSlot = dynamicStacks.getClass().getMethod("getStackInSlot", int.class);
                    Method setStackInSlot = dynamicStacks.getClass().getMethod("setStackInSlot", int.class, ItemStack.class);
                    for (int i = 0; i < slots; i++) {
                        ItemStack existing = (ItemStack) getStackInSlot.invoke(dynamicStacks, i);
                        if (existing.isEmpty()) {
                            setStackInSlot.invoke(dynamicStacks, i, stack.copy());
                            return true;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}