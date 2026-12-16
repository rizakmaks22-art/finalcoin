package com.example.coinbow;

import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class ModEntities {
    public static final ResourceKey<EntityType<?>> COIN_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, CoinBowMod.id("coin"));

    public static final EntityType<CoinEntity> COIN = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            COIN_KEY,
            EntityType.Builder.<CoinEntity>of(CoinEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build(COIN_KEY));

    public static void init() {
        PolymerEntityUtils.registerType(COIN);
    }
}
