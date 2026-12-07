package com.custom.universalencyclopedia.registry;

import com.custom.universalencyclopedia.UniversalEncyclopedia;
import com.custom.universalencyclopedia.item.EncyclopediaItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(UniversalEncyclopedia.MODID);

    public static final DeferredItem<Item> ENCYCLOPEDIA = ITEMS.register("encyclopedia",
            () -> new EncyclopediaItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        modEventBus.addListener(ModItems::addCreative);
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ENCYCLOPEDIA);
        }
    }
}