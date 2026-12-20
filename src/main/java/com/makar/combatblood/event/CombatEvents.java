package com.makar.combatblood.event;

import com.makar.combatblood.CombatBloodMod;
import com.makar.combatblood.config.CombatBloodConfig;
import com.makar.combatblood.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.LivingEntity;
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

    private static final DustParticleOptions BLOOD_DUST =
            new DustParticleOptions(new Vector3f(0.48F, 0.015F, 0.025F), 1.15F);

    private CombatEvents() {
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim.level() instanceof ServerLevel level)) {
            return;
        }

        DamageSource source = event.getSource();
        boolean taczBullet = source.is(TACZ_BULLETS);
        boolean headshot = taczBullet && isHeadshot(source, victim);

        if (headshot) {
            event.setAmount(event.getAmount() * CombatBloodConfig.HEADSHOT_MULTIPLIER.get().floatValue());
        }

        double impactY = getImpactY(source, victim);
        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            spawnImpact(level, victim, impactY, headshot ? 18 : 9);
        }

        int bleedTicks = CombatBloodConfig.BLEED_DURATION_SECONDS.get() * 20;
        if (CombatBloodConfig.WOUND_TRAILS.get() && bleedTicks > 0) {
            CompoundTag data = victim.getPersistentData();
            data.putInt(BLEED_TICKS, Math.max(data.getInt(BLEED_TICKS), bleedTicks));
            Vec3 position = victim.position();
            data.putDouble(LAST_BLEED_X, position.x);
            data.putDouble(LAST_BLEED_Y, position.y);
            data.putDouble(LAST_BLEED_Z, position.z);
        }

        placeGroundStain(level, victim.blockPosition());

        if (victim instanceof Animal animal && CombatBloodConfig.ANIMAL_FLEEING.get()) {
            makeAnimalFlee(animal, source);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity.tickCount % 10 != 0
                || !CombatBloodConfig.WOUND_TRAILS.get()) {
            return;
        }

        CompoundTag data = entity.getPersistentData();
        int remaining = data.getInt(BLEED_TICKS);
        if (remaining <= 0) {
            return;
        }

        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        data.putInt(BLEED_TICKS, Math.max(0, remaining - 10));

        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            double y = entity.getY() + entity.getBbHeight() * 0.38D;
            level.sendParticles(BLOOD_DUST, entity.getX(), y, entity.getZ(),
                    2, 0.12D, 0.12D, 0.12D, 0.005D);
        }

        Vec3 current = entity.position();
        Vec3 last = new Vec3(
                data.getDouble(LAST_BLEED_X),
                data.getDouble(LAST_BLEED_Y),
                data.getDouble(LAST_BLEED_Z)
        );

        if (current.distanceToSqr(last) >= 2.25D) {
            placeGroundStain(level, entity.blockPosition());
            data.putDouble(LAST_BLEED_X, current.x);
            data.putDouble(LAST_BLEED_Y, current.y);
            data.putDouble(LAST_BLEED_Z, current.z);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity.level() instanceof ServerLevel level)) {
            return;
        }

        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            spawnImpact(level, entity, entity.getY() + entity.getBbHeight() * 0.45D, 20);
        }
        placeGroundStain(level, entity.blockPosition());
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

    private static void makeAnimalFlee(Animal animal, DamageSource source) {
        Entity attacker = source.getEntity();
        Vec3 away;

        if (attacker != null && attacker != animal) {
            away = animal.position().subtract(attacker.position());
        } else {
            double angle = animal.getRandom().nextDouble() * Math.PI * 2.0D;
            away = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        }

        if (away.lengthSqr() < 0.001D) {
            away = new Vec3(1.0D, 0.0D, 0.0D);
        }

        away = away.normalize();
        Vec3 destination = animal.position().add(away.scale(16.0D));
        animal.getNavigation().moveTo(destination.x, animal.getY(), destination.z,
                CombatBloodConfig.ANIMAL_FLEE_SPEED.get());
    }
}
