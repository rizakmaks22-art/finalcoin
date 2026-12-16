package com.example.coinbow;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class CoinEntity extends ThrowableItemProjectile implements PolymerEntity {
    private static final int MAX_AGE = 40;
    private static final double COIN_RANGE = 40.0;
    private static final double TARGET_RANGE = 25.0;
    private static final double BONUS_DAMAGE = 2.0;

    private static final Map<AbstractArrow, Integer> HITS = new WeakHashMap<>();

    public CoinEntity(EntityType<? extends CoinEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public EntityType<?> getPolymerEntityType(PacketContext context) {
        return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("snowball"));
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.COIN;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return false;
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!(level() instanceof ServerLevel)) return;
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (!(level() instanceof ServerLevel serverLevel)) return;

        if (tickCount > MAX_AGE) {
            discard();
            return;
        }

        AABB hitBox = getBoundingBox().inflate(0.35);
        List<AbstractArrow> arrows = serverLevel.getEntitiesOfClass(
                AbstractArrow.class,
                getBoundingBox().inflate(6.0),
                a -> a.isAlive() && a.getDeltaMovement().lengthSqr() > 0.25);

        for (AbstractArrow arrow : arrows) {
            Vec3 end = arrow.position();
            Vec3 start = end.subtract(arrow.getDeltaMovement());
            boolean touched = hitBox.contains(end) || hitBox.clip(start, end).isPresent();
            if (touched) {
                ricochet(serverLevel, arrow);
                discard();
                return;
            }
        }
    }

    private void ricochet(ServerLevel level, AbstractArrow arrow) {
        Vec3 from = position().add(0, getBbHeight() / 2.0, 0);
        Vec3 aim = findAim(level, arrow, from);

        level.sendParticles(ParticleTypes.CRIT, from.x, from.y, from.z, 15, 0.2, 0.2, 0.2, 0.2);
        level.playSound(null, from.x, from.y, from.z,
                SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.8f);

        if (aim == null) {
            return;
        }

        double speed = Math.max(arrow.getDeltaMovement().length(), 2.5);
        Vec3 dir = aim.subtract(from).normalize();

        arrow.setPos(from);
        arrow.setDeltaMovement(dir.scale(speed));

        int hits = HITS.merge(arrow, 1, Integer::sum);
        arrow.setBaseDamage(2.0 + BONUS_DAMAGE * hits);

        arrow.setCritArrow(true);
    }

    private Vec3 findAim(ServerLevel level, AbstractArrow arrow, Vec3 from) {
        Entity shooter = arrow.getOwner();

        Optional<CoinEntity> coin = level.getEntitiesOfClass(CoinEntity.class,
                        getBoundingBox().inflate(COIN_RANGE),
                        c -> c != this && c.isAlive() && canSee(level, from, c))
                .stream()
                .min(Comparator.comparingDouble(c -> c.distanceToSqr(this)));
        if (coin.isPresent()) {
            return coin.get().getBoundingBox().getCenter();
        }

        CoinSettings.Entry settings = shooter != null
                ? CoinSettings.get(shooter.getUUID())
                : new CoinSettings.Entry();
        double rangeSqr = TARGET_RANGE * TARGET_RANGE;

        switch (settings.mode) {
            case NEAREST_PLAYER: {
                Optional<ServerPlayer> target = level.players().stream()
                        .filter(p -> p != shooter && p.isAlive() && !p.isSpectator()
                                && p.distanceToSqr(this) <= rangeSqr && canSee(level, from, p))
                        .min(Comparator.comparingDouble(p -> p.distanceToSqr(this)));
                return target.map(p -> p.getBoundingBox().getCenter()).orElse(null);
            }
            case SPECIFIC_PLAYER: {
                UUID wanted = settings.target;
                if (wanted == null) return null;
                Optional<ServerPlayer> target = level.players().stream()
                        .filter(p -> p.getUUID().equals(wanted) && p != shooter && p.isAlive()
                                && !p.isSpectator() && p.distanceToSqr(this) <= rangeSqr
                                && canSee(level, from, p))
                        .findFirst();
                return target.map(p -> p.getBoundingBox().getCenter()).orElse(null);
            }
            case NEAREST_MOB:
            default: {
                Optional<LivingEntity> mob = level.getEntitiesOfClass(LivingEntity.class,
                                getBoundingBox().inflate(TARGET_RANGE),
                                e -> e.isAlive() && e != shooter && !(e instanceof Player)
                                        && e.distanceToSqr(this) <= rangeSqr && canSee(level, from, e))
                        .stream()
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(this)));
                return mob.map(e -> e.getBoundingBox().getCenter()).orElse(null);
            }
        }
    }

    private boolean canSee(ServerLevel level, Vec3 from, Entity target) {
        Vec3 to = target.getBoundingBox().getCenter();
        BlockHitResult hit = level.clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS;
    }
}
