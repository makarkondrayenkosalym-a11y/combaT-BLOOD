package com.makar.combatblood.event;

import com.makar.combatblood.CombatBloodMod;
import com.makar.combatblood.config.CombatBloodConfig;
import com.makar.combatblood.registry.ModBlocks;
import com.makar.combatblood.world.BloodWallStainBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = CombatBloodMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CombatEvents {
    private static final TagKey<DamageType> TACZ_BULLETS =
            TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("tacz", "bullets"));

    private static final String BLEED_TICKS = "combatblood_bleed_ticks";
    private static final String LAST_BLEED_X = "combatblood_last_x";
    private static final String LAST_BLEED_Y = "combatblood_last_y";
    private static final String LAST_BLEED_Z = "combatblood_last_z";
    private static final String PANIC_TICKS = "combatblood_panic_ticks";
    private static final String THREAT_X = "combatblood_threat_x";
    private static final String THREAT_Z = "combatblood_threat_z";

    private static final DustParticleOptions BLOOD_DUST =
            new DustParticleOptions(new Vector3f(0.48F, 0.015F, 0.025F), 1.15F);
    private static final DustParticleOptions DARK_BLOOD_DUST =
            new DustParticleOptions(new Vector3f(0.22F, 0.005F, 0.012F), 0.8F);

    private CombatEvents() {
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim.level() instanceof ServerLevel level)) {
            return;
        }

        DamageSource source = event.getSource();
        if (!causesVisibleWound(source)) {
            return;
        }

        boolean taczBullet = source.is(TACZ_BULLETS);
        boolean headshot = taczBullet && isHeadshot(source, victim);

        if (headshot) {
            event.setAmount(event.getAmount() * CombatBloodConfig.HEADSHOT_MULTIPLIER.get().floatValue());
        }

        double impactY = getImpactY(source, victim);
        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            int particleCount = CombatBloodConfig.IMPACT_PARTICLE_COUNT.get();
            spawnImpact(level, victim, impactY, headshot ? particleCount * 2 : particleCount);
            if (headshot) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                        victim.getX(), impactY, victim.getZ(), 5,
                        0.18D, 0.12D, 0.18D, 0.08D);
            }
        }

        if (CombatBloodConfig.WOUND_TRAILS.get()) {
            int bleedTicks = CombatBloodConfig.BLEED_DURATION_SECONDS.get() * 20;
            if (bleedTicks > 0) {
                CompoundTag data = victim.getPersistentData();
                data.putInt(BLEED_TICKS, Math.max(data.getInt(BLEED_TICKS), bleedTicks));
                Vec3 position = victim.position();
                data.putDouble(LAST_BLEED_X, position.x);
                data.putDouble(LAST_BLEED_Y, position.y);
                data.putDouble(LAST_BLEED_Z, position.z);
            }
        }

        placeGroundStain(level, victim.blockPosition());
        placeWallStain(level, victim, source);

        if (victim instanceof Animal animal && CombatBloodConfig.ANIMAL_FLEEING.get()) {
            startAnimalPanic(animal, source);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity.tickCount % 10 != 0) {
            return;
        }

        CompoundTag data = entity.getPersistentData();

        if (entity instanceof Animal animal && CombatBloodConfig.ANIMAL_FLEEING.get()) {
            tickAnimalPanic(animal, data);
        }

        if (!CombatBloodConfig.WOUND_TRAILS.get()) {
            data.putInt(BLEED_TICKS, 0);
            return;
        }

        int remaining = data.getInt(BLEED_TICKS);
        if (remaining <= 0 || !(entity.level() instanceof ServerLevel level)) {
            return;
        }

        data.putInt(BLEED_TICKS, Math.max(0, remaining - 10));

        if (entity instanceof Animal animal && CombatBloodConfig.ANIMAL_INJURY_FATIGUE.get()) {
            animal.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    25, 0, true, false, false));
        }

        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            double y = entity.getY() + entity.getBbHeight() * 0.38D;
            level.sendParticles(DARK_BLOOD_DUST, entity.getX(), y, entity.getZ(),
                    2, 0.10D, 0.08D, 0.10D, 0.003D);
        }

        Vec3 current = entity.position();
        Vec3 last = new Vec3(
                data.getDouble(LAST_BLEED_X),
                data.getDouble(LAST_BLEED_Y),
                data.getDouble(LAST_BLEED_Z)
        );

        double trailInterval = CombatBloodConfig.BLOOD_TRAIL_INTERVAL_BLOCKS.get();
        if (current.distanceToSqr(last) >= trailInterval * trailInterval) {
            placeGroundStain(level, entity.blockPosition());
            data.putDouble(LAST_BLEED_X, current.x);
            data.putDouble(LAST_BLEED_Y, current.y);
            data.putDouble(LAST_BLEED_Z, current.z);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity.level() instanceof ServerLevel level)
                || !causesVisibleWound(event.getSource())) {
            return;
        }

        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            spawnImpact(level, entity, entity.getY() + entity.getBbHeight() * 0.45D, 20);
        }
        placeGroundStain(level, entity.blockPosition());
        placeWallStain(level, entity, event.getSource());
    }

    private static boolean causesVisibleWound(DamageSource source) {
        // Environmental damage (fire, falls, drowning, poison) should not create blood.
        // Entity-caused melee, projectiles, explosions, and TaCZ bullets do.
        return source.is(TACZ_BULLETS)
                || source.getEntity() != null
                || source.getDirectEntity() != null;
    }

    private static boolean isHeadshot(DamageSource source, LivingEntity target) {
        Entity bullet = source.getDirectEntity();
        if (bullet == null) {
            return false;
        }

        Vec3 hitPosition = bullet.position();
        if (!target.getBoundingBox().inflate(0.30D).contains(hitPosition)) {
            return false;
        }

        double headZone = target.getY() + target.getBbHeight() * 0.78D;
        return hitPosition.y >= headZone;
    }

    private static double getImpactY(DamageSource source, LivingEntity target) {
        Entity direct = source.getDirectEntity();
        if (direct != null) {
            Vec3 position = direct.position();
            if (target.getBoundingBox().inflate(0.30D).contains(position)) {
                return Math.max(target.getY() + 0.10D,
                        Math.min(position.y, target.getY() + target.getBbHeight() - 0.05D));
            }
        }
        return target.getY() + target.getBbHeight() * 0.52D;
    }

    private static void spawnImpact(ServerLevel level, LivingEntity target, double y, int count) {
        double x = target.getX() + (target.getRandom().nextDouble() - 0.5D) * target.getBbWidth() * 0.45D;
        double z = target.getZ() + (target.getRandom().nextDouble() - 0.5D) * target.getBbWidth() * 0.45D;
        level.sendParticles(BLOOD_DUST, x, y, z, count,
                0.22D, 0.16D, 0.22D, 0.025D);
    }

    private static void placeGroundStain(ServerLevel level, BlockPos entityPosition) {
        if (!CombatBloodConfig.GROUND_STAINS.get()) {
            return;
        }

        BlockPos stainPosition = entityPosition.immutable();
        BlockPos groundPosition = stainPosition.below();
        BlockState ground = level.getBlockState(groundPosition);
        if (!ground.isFaceSturdy(level, groundPosition, Direction.UP)) {
            return;
        }

        BlockState current = level.getBlockState(stainPosition);
        if (!(current.isAir() || current.canBeReplaced()) || !level.getFluidState(stainPosition).isEmpty()) {
            return;
        }

        level.setBlock(stainPosition, ModBlocks.BLOOD_STAIN.get().defaultBlockState(), 3);
    }

    private static void placeWallStain(ServerLevel level, LivingEntity target, DamageSource source) {
        if (!CombatBloodConfig.WALL_STAINS.get()) {
            return;
        }

        Entity threat = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        if (threat == null || threat == target) {
            return;
        }

        Vec3 away = target.position().subtract(threat.position());
        if (Math.abs(away.x) + Math.abs(away.z) < 0.001D) {
            return;
        }

        Direction wallDirection;
        if (Math.abs(away.x) > Math.abs(away.z)) {
            wallDirection = away.x >= 0.0D ? Direction.EAST : Direction.WEST;
        } else {
            wallDirection = away.z >= 0.0D ? Direction.SOUTH : Direction.NORTH;
        }

        BlockPos stainPosition = target.blockPosition().above();
        BlockPos wallPosition = stainPosition.relative(wallDirection);
        BlockState wall = level.getBlockState(wallPosition);
        if (!wall.isFaceSturdy(level, wallPosition, wallDirection.getOpposite())) {
            return;
        }

        BlockState current = level.getBlockState(stainPosition);
        if (!current.isAir() || !level.getFluidState(stainPosition).isEmpty()) {
            return;
        }

        BlockState stain = ModBlocks.BLOOD_WALL_STAIN.get().defaultBlockState()
                .setValue(BloodWallStainBlock.FACING, wallDirection);
        level.setBlock(stainPosition, stain, 3);
    }

    private static void startAnimalPanic(Animal animal, DamageSource source) {
        CompoundTag data = animal.getPersistentData();
        data.putInt(PANIC_TICKS, CombatBloodConfig.ANIMAL_FLEE_DURATION_SECONDS.get() * 20);

        Entity attacker = source.getEntity();
        if (attacker != null && attacker != animal) {
            data.putDouble(THREAT_X, attacker.getX());
            data.putDouble(THREAT_Z, attacker.getZ());
        } else {
            double angle = animal.getRandom().nextDouble() * Math.PI * 2.0D;
            double awayX = Math.cos(angle);
            double awayZ = Math.sin(angle);
            data.putDouble(THREAT_X, animal.getX() - awayX);
            data.putDouble(THREAT_Z, animal.getZ() - awayZ);
        }

        tickAnimalPanic(animal, data);
    }

    private static void tickAnimalPanic(Animal animal, CompoundTag data) {
        int panicTicks = data.getInt(PANIC_TICKS);
        if (panicTicks <= 0) {
            return;
        }

        panicTicks = Math.max(0, panicTicks - 10);
        data.putInt(PANIC_TICKS, panicTicks);

        if (panicTicks == 0) {
            animal.getNavigation().stop();
            data.remove(THREAT_X);
            data.remove(THREAT_Z);
            return;
        }

        double awayX = animal.getX() - data.getDouble(THREAT_X);
        double awayZ = animal.getZ() - data.getDouble(THREAT_Z);
        double length = Math.sqrt(awayX * awayX + awayZ * awayZ);

        if (length < 0.001D) {
            double angle = animal.getRandom().nextDouble() * Math.PI * 2.0D;
            awayX = Math.cos(angle);
            awayZ = Math.sin(angle);
            length = 1.0D;
        }

        double distance = CombatBloodConfig.ANIMAL_FLEE_DISTANCE_BLOCKS.get();
        double destinationX = animal.getX() + awayX / length * distance;
        double destinationZ = animal.getZ() + awayZ / length * distance;
        animal.getNavigation().moveTo(destinationX, animal.getY(), destinationZ,
                CombatBloodConfig.ANIMAL_FLEE_SPEED.get());
    }
}
