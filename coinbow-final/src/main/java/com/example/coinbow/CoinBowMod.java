package com.example.coinbow;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class CoinBowMod implements ModInitializer {
    public static final String MOD_ID = "coinbow";

    private static final Map<UUID, Integer> SAVED_COINS = new HashMap<>();

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModItems.init();
        ModEntities.init();

        PolymerResourcePackUtils.addModAssets(MOD_ID);

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player) {
                int count = takeCoins(player.getInventory());
                if (count > 0) {
                    SAVED_COINS.merge(player.getUUID(), count, Integer::sum);
                }
            }
            return true;
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            Integer count = SAVED_COINS.remove(newPlayer.getUUID());
            if (count != null && count > 0) {
                newPlayer.getInventory().add(new ItemStack(ModItems.COIN, count));
            }
        });
    }

    private static int takeCoins(Inventory inventory) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(ModItems.COIN)) {
                total += stack.getCount();
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
        return total;
    }
}
