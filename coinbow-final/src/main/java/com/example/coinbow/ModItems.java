package com.example.coinbow;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class ModItems {
    public static final Item COIN = register("coin");

    private static Item register(String name) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CoinBowMod.id(name));
        Item item = new CoinItem(new Item.Properties()
                .setId(key)
                .component(DataComponents.ITEM_MODEL, CoinBowMod.id(name)));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public static void init() {
    }
}
