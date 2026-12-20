package com.makar.combatblood.event;

import com.makar.combatblood.CombatBloodMod;
import com.makar.combatblood.config.CombatBloodConfig;
import com.makar.combatblood.registry.ModBlocks;
import com.makar.combatblood.world.BloodStainBlock;
import com.makar.combatblood.world.BloodStainBlockEntity;
import com.makar.combatblood.world.BloodWallStainBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = CombatBloodMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CombatEvents {
    private static final TagKey<DamageType> TACZ_BULLETS =
            TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("tacz", "bullets"));

    private static final String BLEED_TICKS = "combatblood_bleed_ticks";
    private static final String BLEED_SEVERITY = "combatblood_bleed_severity";
    private static final String LAST_BLEED_X = "combatblood_last_x";
    private static final String LAST_BLEED_Y = "combatblood_last_y";
    private static final String LAST_BLEED_Z = "combatblood_last_z";
    private static final String PANIC_TICKS = "combatblood_panic_ticks";
    private static final String PANIC_SEVERITY = "combatblood_panic_severity";
    private static final String THREAT_X = "combatblood_threat_x";
    private static final String THREAT_Z = "combatblood_threat_z";
    private static final String FOOTPRINTS_LEFT = "combatblood_footprints_left";
    private static final String FOOTPRINT_COLOR = "combatblood_footprint_color";
    private static final String FOOTPRINT_COOLDOWN = "combatblood_footprint_cooldown";
    private static final String WAS_IN_BLOOD = "combatblood_was_in_blood";
    private static final String TACZ_HEADSHOT = "combatblood_tacz_headshot";
    private static final String TACZ_GUN_ID = "combatblood_tacz_gun_id";
    private static final String ANIMAL_BLEED_OUT_TICKS = "combatblood_animal_bleedout_ticks";
    private static final String ANIMAL_BLEED_OUT_TOTAL = "combatblood_animal_bleedout_total";
    private static final String ANIMAL_BLEED_DAMAGE_TICKS = "combatblood_animal_bleed_damage_ticks";
    private static final String ANIMAL_BLEED_CAUSED_DEATH = "combatblood_animal_bleed_death";
    private static final String ANIMAL_ADRENALINE_TICKS = "combatblood_animal_adrenaline_ticks";
    private static final String BLEED_FATAL_WOUND = "combatblood_bleed_fatal_wound";
    private static final String BLEED_CREATURE_DESCRIPTION = "combatblood_bleed_creature_description";
    private static final String VANILLA_HUNT_HEALTH_APPLIED = "combatblood_hunt_health_applied";
    private static final String FOOTPRINT_CREATURE_DESCRIPTION = "combatblood_footprint_creature_description";
    private static final String FOOTPRINT_SEVERITY = "combatblood_footprint_severity";
    private static final String FOOTPRINT_FATAL = "combatblood_footprint_fatal";
    private static final String BLEED_POOL_GROWTH_TICKS = "combatblood_pool_growth_ticks";
    private static final String BLEED_POOL_GROWTH_STAGE = "combatblood_pool_growth_stage";

    private CombatEvents() {
    }

    /**
     * Registers TaCZ's pre-hit hook only when TaCZ is installed.
     * Reflection keeps Combat Blood standalone and avoids a required TaCZ dependency.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void registerOptionalTaczIntegration() {
        try {
            Class<?> preEventClass = Class.forName(
                    "com.tacz.guns.api.event.common.EntityHurtByGunEvent$Pre",
                    false,
                    CombatEvents.class.getClassLoader()
            );
            if (!Event.class.isAssignableFrom(preEventClass)) {
                return;
            }
            @SuppressWarnings("unchecked")
            Class<Event> typedEventClass = (Class<Event>) preEventClass;
            MinecraftForge.EVENT_BUS.addListener(
                    EventPriority.HIGHEST,
                    false,
                    typedEventClass,
                    CombatEvents::captureTaczHeadshot
            );
        } catch (ClassNotFoundException ignored) {
            // TaCZ is optional. Vanilla / other projectile hits continue to work.
        }
    }

    private static void captureTaczHeadshot(Event event) {
        try {
            Class<?> eventType = event.getClass();
            Entity bullet = (Entity) eventType.getMethod("getBullet").invoke(event);
            Object headshot = eventType.getMethod("isHeadShot").invoke(event);
            Object gunId = eventType.getMethod("getGunId").invoke(event);
            if (bullet == null) {
                return;
            }
            CompoundTag bulletData = bullet.getPersistentData();
            bulletData.putBoolean(TACZ_HEADSHOT, Boolean.TRUE.equals(headshot));
            bulletData.putString(TACZ_GUN_ID, gunId == null ? "" : gunId.toString());
        } catch (ReflectiveOperationException | ClassCastException ignored) {
            // A TaCZ API change should disable the optional visual hook, not crash the game.
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Animal animal)
                || !CombatBloodConfig.VANILLA_HUNTING_HEALTH_BOOST.get()) {
            return;
        }
        EntityType<?> type = animal.getType();
        if (type != EntityType.COW && type != EntityType.SHEEP && type != EntityType.PIG) {
            return;
        }
        AttributeInstance maxHealth = animal.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        double configuredHealth = CombatBloodConfig.VANILLA_HUNTING_ANIMAL_HEALTH.get();
        CompoundTag data = animal.getPersistentData();
        if (!data.getBoolean(VANILLA_HUNT_HEALTH_APPLIED)) {
            maxHealth.setBaseValue(configuredHealth);
            animal.setHealth((float) configuredHealth);
            data.putBoolean(VANILLA_HUNT_HEALTH_APPLIED, true);
        } else {
            maxHealth.setBaseValue(configuredHealth);
            if (animal.getHealth() > configuredHealth) {
                animal.setHealth((float) configuredHealth);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim.level() instanceof ServerLevel level)
                || event.getAmount() <= 0.0F) {
            return;
        }

        DamageSource source = event.getSource();
        if (!causesVisibleWound(source)) {
            return;
        }

        int bloodColor = getBloodColor(victim);
        if (bloodColor < 0) {
            return;
        }

        boolean taczBullet = source.is(TACZ_BULLETS);
        Entity bullet = source.getDirectEntity();
        CompoundTag bulletData = bullet == null ? new CompoundTag() : bullet.getPersistentData();
        boolean exactTaczHeadshot = bulletData.contains(TACZ_HEADSHOT);
        boolean headshot = taczBullet && (exactTaczHeadshot
                ? bulletData.getBoolean(TACZ_HEADSHOT)
                : isHeadshot(source, victim));
        String gunId = bulletData.getString(TACZ_GUN_ID);
        boolean shotgunHeadshot = headshot && isShotgunGun(gunId);
        // TaCZ has already applied its native headshot multiplier before LivingHurtEvent.
        // Combat Blood changes visuals only and never modifies weapon damage.
        float scaledDamage = event.getAmount() * CombatBloodConfig.BLOOD_AMOUNT_MULTIPLIER.get().floatValue();
        int hitSeverity = getHitSeverity(scaledDamage);
        CompoundTag data = victim.getPersistentData();
        boolean continuingWound = data.getInt(BLEED_TICKS) > 0
                || data.getInt(ANIMAL_BLEED_OUT_TICKS) > 0;
        int previousSeverity = continuingWound ? data.getInt(BLEED_SEVERITY) : 0;
        int severity = Math.min(3, Math.max(previousSeverity, hitSeverity));
        if (!continuingWound) {
            data.putBoolean(BLEED_FATAL_WOUND, false);
        }
        boolean fatalWound = data.getBoolean(BLEED_FATAL_WOUND)
                || event.getAmount() >= victim.getHealth()
                || (victim instanceof Animal && CombatBloodConfig.ANIMAL_BLEED_OUT.get() && severity >= 3);
        data.putBoolean(BLEED_FATAL_WOUND, fatalWound);
        String creatureDescriptionId = victim.getType().getDescriptionId();
        data.putString(BLEED_CREATURE_DESCRIPTION, creatureDescriptionId);

        double impactY = getImpactY(source, victim);
        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            int particleCount = CombatBloodConfig.IMPACT_PARTICLE_COUNT.get() * severity;
            if (headshot) {
                particleCount = Math.round(particleCount
                        * CombatBloodConfig.HEADSHOT_VISUAL_MULTIPLIER.get().floatValue());
            }
            if (shotgunHeadshot) {
                particleCount = Math.round(particleCount
                        * CombatBloodConfig.SHOTGUN_HEADSHOT_VISUAL_MULTIPLIER.get().floatValue());
            }
            spawnImpact(level, victim, impactY, Math.min(100, particleCount), bloodColor);
            if (shotgunHeadshot) {
                spawnShotgunHeadshotBurst(level, victim, impactY, bloodColor);
            } else if (headshot) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                        victim.getX(), impactY, victim.getZ(), 7,
                        0.18D, 0.12D, 0.18D, 0.08D);
            }
        }

        int animalBleedOutTicks = 0;
        if (victim instanceof Animal animal && CombatBloodConfig.ANIMAL_BLEED_OUT.get()) {
            animalBleedOutTicks = startAnimalBloodLoss(animal, data, severity);
        }

        if (CombatBloodConfig.WOUND_TRAILS.get()) {
            int baseTicks = CombatBloodConfig.BLEED_DURATION_SECONDS.get() * 20;
            int woundTicks = Math.min(baseTicks * 2, baseTicks + (baseTicks / 4) * (severity - 1));
            woundTicks = Math.max(woundTicks, animalBleedOutTicks);
            int previousBleedTicks = data.getInt(BLEED_TICKS);
            data.putInt(BLEED_TICKS, Math.max(previousBleedTicks, woundTicks));
            data.putInt(BLEED_SEVERITY, severity);

            int maxPoolBlocks = Math.max(1, CombatBloodConfig.MAX_PUDDLE_BLOCKS.get());
            if (previousBleedTicks <= 0) {
                data.putInt(BLEED_POOL_GROWTH_STAGE, 0);
                data.putInt(BLEED_POOL_GROWTH_TICKS,
                        CombatBloodConfig.BLEED_POOL_GROWTH_INTERVAL_SECONDS.get() * 20);
            } else {
                int acceleratedStage = Math.min(maxPoolBlocks - 1,
                        data.getInt(BLEED_POOL_GROWTH_STAGE) + Math.max(1, hitSeverity));
                data.putInt(BLEED_POOL_GROWTH_STAGE, acceleratedStage);
                // Repeated hits make the pool expand sooner instead of waiting for the next interval.
                data.putInt(BLEED_POOL_GROWTH_TICKS,
                        Math.min(data.getInt(BLEED_POOL_GROWTH_TICKS), 20));
            }

            Vec3 position = victim.position();
            data.putDouble(LAST_BLEED_X, position.x);
            data.putDouble(LAST_BLEED_Y, position.y);
            data.putDouble(LAST_BLEED_Z, position.z);
        }

        // Even a modest confirmed hit leaves a visible starting pool; later bleeding expands it.
        float poolDamage = Math.max(5.0F, event.getAmount());
        if (shotgunHeadshot) {
            poolDamage *= CombatBloodConfig.SHOTGUN_HEADSHOT_POOL_MULTIPLIER.get().floatValue();
        }
        int woundPattern = getWoundPattern(severity, fatalWound, level);
        placeBloodPool(level, victim.blockPosition(), poolDamage, bloodColor, false,
                creatureDescriptionId, severity, fatalWound);
        placeWallStain(level, victim, source, bloodColor, woundPattern,
                creatureDescriptionId, severity, fatalWound);

        if (victim instanceof Animal animal && CombatBloodConfig.ANIMAL_FLEEING.get()) {
            startAnimalPanic(animal, source, severity);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity.tickCount % 10 != 0
                || !(entity.level() instanceof ServerLevel level)) {
            return;
        }

        CompoundTag data = entity.getPersistentData();

        if (entity instanceof ServerPlayer player && CombatBloodConfig.HUNTING_TRACKING.get()
                && player.tickCount % 20 == 0) {
            tickHuntingTracking(player, level);
        }

        if (entity instanceof Animal animal) {
            tickAnimalAdrenaline(animal, data);
            if (CombatBloodConfig.ANIMAL_FLEEING.get()) {
                tickAnimalPanic(animal, data);
            } else if (data.getInt(PANIC_TICKS) > 0) {
                data.remove(PANIC_TICKS);
                data.remove(PANIC_SEVERITY);
                data.remove(THREAT_X);
                data.remove(THREAT_Z);
                animal.getNavigation().stop();
            }
            tickAnimalBloodLoss(animal, level, data);
            if (!animal.isAlive()) {
                return;
            }
        }

        if (!CombatBloodConfig.WOUND_TRAILS.get()) {
            data.remove(BLEED_TICKS);
            data.remove(BLEED_POOL_GROWTH_TICKS);
            data.remove(BLEED_POOL_GROWTH_STAGE);
            if (!(entity instanceof Animal) || data.getInt(ANIMAL_BLEED_OUT_TICKS) <= 0) {
                data.remove(BLEED_SEVERITY);
            }
            return;
        }

        int remaining = data.getInt(BLEED_TICKS);
        if (remaining <= 0) {
            if (!(entity instanceof Animal) || data.getInt(ANIMAL_BLEED_OUT_TICKS) <= 0) {
                data.remove(BLEED_SEVERITY);
                data.remove(BLEED_POOL_GROWTH_TICKS);
                data.remove(BLEED_POOL_GROWTH_STAGE);
                data.remove(BLEED_FATAL_WOUND);
                data.remove(BLEED_CREATURE_DESCRIPTION);
            }
            return;
        }

        int severity = Math.max(1, Math.min(3, data.getInt(BLEED_SEVERITY)));
        data.putInt(BLEED_TICKS, Math.max(0, remaining - 10));

        int bloodColor = getBloodColor(entity);
        if (bloodColor >= 0 && CombatBloodConfig.BLOOD_PARTICLES.get()
                && CombatBloodConfig.BODY_BLOOD_PARTICLES.get()) {
            emitBodyBlood(level, entity, bloodColor, severity);
        }

        // Bleeding continues to feed a pool beneath a stationary target.
        if (CombatBloodConfig.GROUND_STAINS.get()) {
            int poolCooldown = data.getInt(BLEED_POOL_GROWTH_TICKS);
            if (poolCooldown <= 10) {
                int maxPoolBlocks = Math.max(1, CombatBloodConfig.MAX_PUDDLE_BLOCKS.get());
                int growthStage = Math.max(0,
                        Math.min(maxPoolBlocks - 1, data.getInt(BLEED_POOL_GROWTH_STAGE)));
                float growthDamage = 5.0F * (growthStage + 2);
                placeBloodPool(level, entity.blockPosition(), growthDamage, bloodColor, false,
                        data.getString(BLEED_CREATURE_DESCRIPTION), severity,
                        data.getBoolean(BLEED_FATAL_WOUND));
                data.putInt(BLEED_POOL_GROWTH_STAGE, Math.min(maxPoolBlocks - 1, growthStage + 1));
                data.putInt(BLEED_POOL_GROWTH_TICKS,
                        CombatBloodConfig.BLEED_POOL_GROWTH_INTERVAL_SECONDS.get() * 20);
            } else {
                data.putInt(BLEED_POOL_GROWTH_TICKS, poolCooldown - 10);
            }
        }

        Vec3 current = entity.position();
        Vec3 last = new Vec3(
                data.getDouble(LAST_BLEED_X),
                data.getDouble(LAST_BLEED_Y),
                data.getDouble(LAST_BLEED_Z)
        );

        double trailInterval = Math.max(0.25D,
                CombatBloodConfig.BLOOD_TRAIL_INTERVAL_BLOCKS.get() / (0.85D + severity * 0.12D));
        double travelled = Math.sqrt(current.distanceToSqr(last));
        if (travelled >= trailInterval) {
            // Interpolate intermediate marks so a fast-moving target does not leave broken gaps.
            int marks = Math.min(16, Math.max(1, (int) Math.floor(travelled / trailInterval)));
            for (int i = 1; i <= marks; i++) {
                double fraction = Math.min(1.0D, i * trailInterval / travelled);
                double x = last.x + (current.x - last.x) * fraction;
                double z = last.z + (current.z - last.z) * fraction;
                BlockPos markPosition = BlockPos.containing(x, current.y, z);
                int pattern = getWoundPattern(severity, data.getBoolean(BLEED_FATAL_WOUND), level);
                placeSingleGroundStain(level, markPosition, bloodColor, pattern,
                        data.getString(BLEED_CREATURE_DESCRIPTION), severity,
                        data.getBoolean(BLEED_FATAL_WOUND));
            }
            data.putDouble(LAST_BLEED_X, current.x);
            data.putDouble(LAST_BLEED_Y, current.y);
            data.putDouble(LAST_BLEED_Z, current.z);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        boolean bledOut = entity.getPersistentData().getBoolean(ANIMAL_BLEED_CAUSED_DEATH);
        if (entity.level().isClientSide || !(entity.level() instanceof ServerLevel level)
                || (!causesVisibleWound(event.getSource()) && !bledOut)) {
            return;
        }

        int bloodColor = getBloodColor(entity);
        if (bloodColor < 0) {
            return;
        }

        boolean explosion = isExplosiveDamage(event.getSource());
        int severity = Math.max(1, Math.min(3, entity.getPersistentData().getInt(BLEED_SEVERITY)));
        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            spawnImpact(level, entity, entity.getY() + entity.getBbHeight() * 0.45D,
                    explosion ? 48 : bledOut ? 28 : 14 + severity * 6, bloodColor);
        }

        float deathAmount = explosion ? 40.0F
                : bledOut ? 14.0F
                : Math.max(5.0F, severity * 4.5F);
        String creatureDescriptionId = entity.getType().getDescriptionId();
        int deathPattern = getWoundPattern(severity, true, level);
        placeBloodPool(level, entity.blockPosition(), deathAmount, bloodColor, explosion,
                creatureDescriptionId, severity, true);
        placeWallStain(level, entity, event.getSource(), bloodColor, deathPattern,
                creatureDescriptionId, severity, true);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.level().isClientSide) {
            return;
        }
        if (player.tickCount % 10 == 0 && CombatBloodConfig.BLOOD_INSPECTION_HINT.get()) {
            tickBloodInspection(player);
        }
        if (!CombatBloodConfig.PLAYER_BLOODY_FOOTPRINTS.get()) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        BlockPos feetPos = player.blockPosition();
        boolean standingInBlood = player.level().getBlockState(feetPos).is(ModBlocks.BLOOD_STAIN.get())
                && player.level().getBlockEntity(feetPos) instanceof BloodStainBlockEntity;
        if (standingInBlood && !data.getBoolean(WAS_IN_BLOOD)) {
            BloodStainBlockEntity stain = (BloodStainBlockEntity) player.level().getBlockEntity(feetPos);
            data.putInt(FOOTPRINTS_LEFT, CombatBloodConfig.PLAYER_FOOTPRINT_COUNT.get());
            data.putInt(FOOTPRINT_COLOR, stain.getBloodColor());
            data.putString(FOOTPRINT_CREATURE_DESCRIPTION, stain.getCreatureDescriptionId());
            data.putInt(FOOTPRINT_SEVERITY, stain.getWoundSeverity());
            data.putBoolean(FOOTPRINT_FATAL, stain.isFatalWound());
        }
        data.putBoolean(WAS_IN_BLOOD, standingInBlood);
        int cooldown = data.getInt(FOOTPRINT_COOLDOWN);
        if (cooldown > 0) {
            data.putInt(FOOTPRINT_COOLDOWN, cooldown - 1);
            return;
        }
        int left = data.getInt(FOOTPRINTS_LEFT);
        if (left <= 0 || !player.onGround() || player.getDeltaMovement().horizontalDistanceSqr() < 0.0025D) {
            return;
        }
        Vec3 movement = player.getDeltaMovement();
        double length = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
        if (length < 0.001D) {
            Vec3 look = player.getLookAngle();
            movement = new Vec3(look.x, 0.0D, look.z);
            length = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
        }
        if (length < 0.001D) {
            return;
        }
        int backX = (int) Math.round(-movement.x / length);
        int backZ = (int) Math.round(-movement.z / length);
        BlockPos footprintPos = feetPos.offset(backX, 0, backZ);
        int pattern = getWoundPattern(data.getInt(FOOTPRINT_SEVERITY),
                data.getBoolean(FOOTPRINT_FATAL), (ServerLevel) player.level());
        if (placeSingleGroundStain((ServerLevel) player.level(), footprintPos,
                data.getInt(FOOTPRINT_COLOR), pattern,
                data.getString(FOOTPRINT_CREATURE_DESCRIPTION),
                data.getInt(FOOTPRINT_SEVERITY), data.getBoolean(FOOTPRINT_FATAL))) {
            data.putInt(FOOTPRINTS_LEFT, left - 1);
            data.putInt(FOOTPRINT_COOLDOWN, CombatBloodConfig.PLAYER_FOOTPRINT_INTERVAL_TICKS.get());
        }
    }

    @SubscribeEvent
    public static void onRightClickBlood(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || !event.getEntity().isCrouching()
                || !CombatBloodConfig.BLOOD_INSPECTION_HINT.get()) {
            return;
        }
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof BloodStainBlockEntity stain) {
            displayBloodInspection(event.getEntity(), stain, event.getLevel());
        }
    }

    private static void tickBloodInspection(ServerPlayer player) {
        HitResult hit = player.pick(6.0D, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK || !(hit instanceof BlockHitResult blockHit)) {
            return;
        }
        if (player.level().getBlockEntity(blockHit.getBlockPos()) instanceof BloodStainBlockEntity stain) {
            displayBloodInspection(player, stain, player.level());
        }
    }

    private static void displayBloodInspection(Player player, BloodStainBlockEntity stain,
                                               net.minecraft.world.level.Level level) {
        Component creature = stain.getCreatureDescriptionId().isBlank()
                ? Component.translatable("combatblood.stain.source.unknown")
                : Component.translatable(stain.getCreatureDescriptionId());
        int severityValue = stain.getWoundSeverity();
        String severityKey = switch (severityValue) {
            case 1 -> "light";
            case 2 -> "moderate";
            case 3 -> "severe";
            default -> "unknown";
        };
        String fatalityKey = severityValue <= 0 ? "unknown"
                : stain.isFatalWound() ? "fatal" : "nonfatal";
        Component freshness = Component.translatable(
                "combatblood.stain.freshness." + stain.getFreshnessKey(level));
        player.displayClientMessage(Component.translatable(
                "combatblood.stain.inspect_detail",
                freshness,
                stain.getAgeSeconds(level),
                creature,
                Component.translatable("combatblood.stain.severity." + severityKey),
                Component.translatable("combatblood.stain.fatality." + fatalityKey)
        ), true);
    }

    private static boolean isShotgunGun(String gunId) {
        if (gunId == null || gunId.isBlank()) {
            return false;
        }
        String normalized = gunId.trim().toLowerCase(Locale.ROOT);
        for (String configuredId : CombatBloodConfig.SHOTGUN_GUN_IDS.get()) {
            if (configuredId != null && normalized.equals(configuredId.trim().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static void spawnShotgunHeadshotBurst(ServerLevel level, LivingEntity target,
                                                  double y, int bloodColor) {
        int count = CombatBloodConfig.SHOTGUN_HEADSHOT_EXTRA_PARTICLES.get();
        double x = target.getX();
        double z = target.getZ();
        level.sendParticles(bloodDust(bloodColor, 1.55F), x, y, z, count,
                0.58D, 0.32D, 0.58D, 0.10D);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                x, y, z, 14, 0.35D, 0.22D, 0.35D, 0.12D);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                x, y, z, 7, 0.20D, 0.12D, 0.20D, 0.025D);
    }

    private static int getHitSeverity(float damage) {
        if (damage >= 8.0F) {
            return 3;
        }
        if (damage >= 4.0F) {
            return 2;
        }
        return 1;
    }

    private static int getPattern(float damage) {
        return (getHitSeverity(damage) - 1) * 8;
    }

    private static boolean causesVisibleWound(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (source.is(TACZ_BULLETS) || direct instanceof Projectile || isExplosiveDamage(source)) {
            return true;
        }

        // Melee hits use the living attacker as their direct entity. Environmental damage,
        // entity pushing, falls, suffocation and status effects must not start a blood trail.
        Entity attacker = source.getEntity();
        return attacker instanceof LivingEntity && direct == attacker;
    }

    private static boolean isExplosiveDamage(DamageSource source) {
        String messageId = source.type().msgId().toLowerCase(Locale.ROOT);
        return messageId.contains("explosion")
                || (source.getEntity() != null && source.getEntity().getType() == EntityType.CREEPER);
    }

    private static int getBloodColor(LivingEntity entity) {
        if (entity.getType() == EntityType.IRON_GOLEM || entity.getType() == EntityType.SNOW_GOLEM) {
            return -1;
        }
        if (!CombatBloodConfig.COLORED_BLOOD.get()) {
            return 0x8B1018;
        }
        EntityType<?> type = entity.getType();
        if (type == EntityType.ENDERMAN || type == EntityType.ENDER_DRAGON) {
            return 0x9146C8;
        }
        if (type == EntityType.CREEPER || type == EntityType.SLIME) {
            return 0x69B83D;
        }
        if (type == EntityType.MAGMA_CUBE || type == EntityType.BLAZE) {
            return 0xE17A2D;
        }
        if (type == EntityType.WARDEN || type == EntityType.GUARDIAN || type == EntityType.ELDER_GUARDIAN) {
            return 0x268CA4;
        }
        if (type == EntityType.WITHER || type == EntityType.WITHER_SKELETON) {
            return 0x242126;
        }
        if (type == EntityType.SPIDER || type == EntityType.CAVE_SPIDER) {
            return 0xC6A43A;
        }
        return 0x8B1018;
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
        return hitPosition.y >= target.getY() + target.getBbHeight() * 0.78D;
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

    private static DustParticleOptions bloodDust(int rgb, float scale) {
        float red = ((rgb >> 16) & 0xFF) / 255.0F;
        float green = ((rgb >> 8) & 0xFF) / 255.0F;
        float blue = (rgb & 0xFF) / 255.0F;
        return new DustParticleOptions(new Vector3f(red, green, blue), scale);
    }

    private static void spawnImpact(ServerLevel level, LivingEntity target, double y, int count, int bloodColor) {
        double x = target.getX() + (target.getRandom().nextDouble() - 0.5D) * target.getBbWidth() * 0.45D;
        double z = target.getZ() + (target.getRandom().nextDouble() - 0.5D) * target.getBbWidth() * 0.45D;
        level.sendParticles(bloodDust(bloodColor, 1.15F), x, y, z, count,
                0.22D, 0.16D, 0.22D, 0.025D);
    }

    private static void emitBodyBlood(ServerLevel level, LivingEntity entity, int color, int severity) {
        for (int i = 0; i < severity; i++) {
            double x = entity.getX() + (entity.getRandom().nextDouble() - 0.5D) * entity.getBbWidth() * 0.75D;
            double y = entity.getY() + 0.15D + entity.getRandom().nextDouble()
                    * Math.max(0.1D, entity.getBbHeight() * 0.8D);
            double z = entity.getZ() + (entity.getRandom().nextDouble() - 0.5D) * entity.getBbWidth() * 0.75D;
            level.sendParticles(bloodDust(color, 0.65F), x, y, z, 1,
                    0.035D, 0.035D, 0.035D, 0.002D);
        }
    }

    private static void placeBloodPool(ServerLevel level, BlockPos center, float damage,
                                       int color, boolean explosion, String creatureDescriptionId,
                                       int severity, boolean fatal) {
        if (!CombatBloodConfig.GROUND_STAINS.get()) return;
        float amount = damage * CombatBloodConfig.BLOOD_AMOUNT_MULTIPLIER.get().floatValue();
        int visualTier = fatal ? 2 : Math.max(0, Math.min(1, severity - 1));
        int blocks = 1 + Math.max(0, (int) Math.floor(amount / 5.0F));
        if (explosion && CombatBloodConfig.EXPLOSION_SPLATTER.get()) blocks = Math.max(blocks, 9);
        blocks = Math.min(blocks, CombatBloodConfig.MAX_PUDDLE_BLOCKS.get());

        List<BlockPos> placed = new ArrayList<>();
        int firstPattern = visualTier * 8 + level.random.nextInt(8);
        if (placeSingleGroundStain(level, center, color, firstPattern,
                creatureDescriptionId, severity, fatal)) {
            placed.add(center.immutable());
        }
        for (int index = 0; index < placed.size() && placed.size() < blocks; index++) {
            BlockPos anchor = placed.get(index);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighbor = anchor.relative(direction);
                if (level.getBlockState(neighbor).is(ModBlocks.BLOOD_STAIN.get())
                        && !placed.contains(neighbor)) {
                    placed.add(neighbor.immutable());
                    if (placed.size() >= blocks) break;
                }
            }
        }
        int attempts = Math.max(10, blocks * 8);
        while (placed.size() < blocks && attempts-- > 0) {
            BlockPos anchor = placed.isEmpty() ? center : placed.get(level.random.nextInt(placed.size()));
            Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(level.random);
            BlockPos candidate = anchor.relative(direction);
            if (explosion && level.random.nextBoolean()) {
                candidate = candidate.relative(Direction.Plane.HORIZONTAL.getRandomDirection(level.random));
            }
            int pattern = visualTier * 8 + level.random.nextInt(8);
            if (placeSingleGroundStain(level, candidate, color, pattern,
                    creatureDescriptionId, severity, fatal) && !placed.contains(candidate)) {
                placed.add(candidate.immutable());
            }
        }
    }

    private static boolean placeSingleGroundStain(ServerLevel level, BlockPos position, int color, int pattern,
                                                   String creatureDescriptionId, int severity, boolean fatal) {
        BlockPos stainPosition = position.immutable();
        BlockPos groundPosition = stainPosition.below();
        BlockState ground = level.getBlockState(groundPosition);
        if (!ground.isFaceSturdy(level, groundPosition, Direction.UP)) return false;
        BlockState current = level.getBlockState(stainPosition);
        if (current.is(ModBlocks.BLOOD_STAIN.get())) {
            int oldPattern = current.getValue(BloodStainBlock.PATTERN);
            int chosenTier = fatal ? 2
                    : Math.max(Math.min(1, oldPattern / 8), Math.min(1, pattern / 8));
            int mergedPattern = chosenTier * 8 + level.random.nextInt(8);
            level.setBlock(stainPosition, current.setValue(BloodStainBlock.PATTERN, mergedPattern), 3);
            if (level.getBlockEntity(stainPosition) instanceof BloodStainBlockEntity stain) {
                stain.setBlood(color, creatureDescriptionId, severity, fatal);
            }
            level.scheduleTick(stainPosition, ModBlocks.BLOOD_STAIN.get(),
                    Math.min(200, CombatBloodConfig.STAIN_LIFETIME_SECONDS.get() * 20));
            return true;
        }
        if (!(current.isAir() || current.canBeReplaced()) || !level.getFluidState(stainPosition).isEmpty()) return false;
        BlockState state = ModBlocks.BLOOD_STAIN.get().defaultBlockState()
                .setValue(BloodStainBlock.PATTERN, Math.floorMod(pattern, 24));
        if (!level.setBlock(stainPosition, state, 3)) return false;
        if (level.getBlockEntity(stainPosition) instanceof BloodStainBlockEntity stain) {
            stain.setBlood(color, creatureDescriptionId, severity, fatal);
        }
        return true;
    }

    private static void placeWallStain(ServerLevel level, LivingEntity target, DamageSource source,
                                       int color, int pattern, String creatureDescriptionId,
                                       int severity, boolean fatal) {
        if (!CombatBloodConfig.WALL_STAINS.get()) return;
        Entity threat = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        if (threat == null || threat == target) return;
        Vec3 away = target.position().subtract(threat.position());
        if (Math.abs(away.x) + Math.abs(away.z) < 0.001D) return;
        Direction wallDirection = Math.abs(away.x) > Math.abs(away.z)
                ? (away.x >= 0.0D ? Direction.EAST : Direction.WEST)
                : (away.z >= 0.0D ? Direction.SOUTH : Direction.NORTH);
        BlockPos stainPosition = target.blockPosition().above();
        BlockPos wallPosition = stainPosition.relative(wallDirection);
        BlockState wall = level.getBlockState(wallPosition);
        if (!wall.isFaceSturdy(level, wallPosition, wallDirection.getOpposite())) return;
        BlockState current = level.getBlockState(stainPosition);
        if (current.is(ModBlocks.BLOOD_WALL_STAIN.get())) {
            int variant = fatal ? 16 + level.random.nextInt(8)
                    : Math.min(1, pattern / 8) * 8 + level.random.nextInt(8);
            level.setBlock(stainPosition, current.setValue(BloodWallStainBlock.PATTERN, variant), 3);
            if (level.getBlockEntity(stainPosition) instanceof BloodStainBlockEntity stain) {
                stain.setBlood(color, creatureDescriptionId, severity, fatal);
            }
            level.scheduleTick(stainPosition, ModBlocks.BLOOD_WALL_STAIN.get(),
                    Math.min(200, CombatBloodConfig.STAIN_LIFETIME_SECONDS.get() * 20));
            return;
        }
        if (!(current.isAir() || current.canBeReplaced()) || !level.getFluidState(stainPosition).isEmpty()) return;
        BlockState stainState = ModBlocks.BLOOD_WALL_STAIN.get().defaultBlockState()
                .setValue(BloodWallStainBlock.FACING, wallDirection)
                .setValue(BloodWallStainBlock.PATTERN, Math.floorMod(pattern + level.random.nextInt(8), 24));
        if (level.setBlock(stainPosition, stainState, 3)
                && level.getBlockEntity(stainPosition) instanceof BloodStainBlockEntity stain) {
            stain.setBlood(color, creatureDescriptionId, severity, fatal);
        }
    }

    private static int startAnimalBloodLoss(Animal animal, CompoundTag data, int severity) {
        int durationTicks = CombatBloodConfig.ANIMAL_BLEED_OUT_DURATION_SECONDS.get() * 20;
        int remainingTicks = data.getInt(ANIMAL_BLEED_OUT_TICKS);
        int totalTicks = data.getInt(ANIMAL_BLEED_OUT_TOTAL);
        if (remainingTicks <= 0) {
            remainingTicks = durationTicks;
            totalTicks = durationTicks;
            int interval = Math.max(60,
                    (CombatBloodConfig.ANIMAL_BLEED_DAMAGE_INTERVAL_SECONDS.get() - severity * 2) * 20);
            data.putInt(ANIMAL_BLEED_DAMAGE_TICKS, interval);
        } else {
            remainingTicks = Math.max(remainingTicks, durationTicks);
            totalTicks = Math.max(totalTicks, durationTicks);
        }
        data.putInt(ANIMAL_BLEED_OUT_TICKS, remainingTicks);
        data.putInt(ANIMAL_BLEED_OUT_TOTAL, totalTicks);
        data.putInt(BLEED_SEVERITY, Math.max(data.getInt(BLEED_SEVERITY), severity));
        return remainingTicks;
    }

    private static void tickAnimalBloodLoss(Animal animal, ServerLevel level, CompoundTag data) {
        if (!CombatBloodConfig.ANIMAL_BLEED_OUT.get()) {
            data.remove(ANIMAL_BLEED_OUT_TICKS);
            data.remove(ANIMAL_BLEED_OUT_TOTAL);
            data.remove(ANIMAL_BLEED_DAMAGE_TICKS);
            return;
        }

        int remaining = data.getInt(ANIMAL_BLEED_OUT_TICKS);
        if (remaining <= 0) {
            return;
        }

        int severity = Math.max(1, Math.min(3, data.getInt(BLEED_SEVERITY)));
        int total = Math.max(1, data.getInt(ANIMAL_BLEED_OUT_TOTAL));
        double progress = 1.0D - (remaining / (double) total);

        if (CombatBloodConfig.ANIMAL_INJURY_FATIGUE.get()
                && data.getInt(ANIMAL_ADRENALINE_TICKS) <= 0) {
            int slownessAmplifier = progress >= 0.75D ? 2 : progress >= 0.50D ? 1
                    : progress >= 0.25D ? 0 : -1;
            if (slownessAmplifier >= 0) {
                animal.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        30, slownessAmplifier, true, false, false));
            }
        }

        int damageCooldown = data.getInt(ANIMAL_BLEED_DAMAGE_TICKS);
        if (damageCooldown <= 10) {
            float baseDamage = CombatBloodConfig.ANIMAL_BLEED_DAMAGE_AMOUNT.get().floatValue();
            float damage = baseDamage * (0.65F + 0.25F * severity);
            data.putBoolean(ANIMAL_BLEED_CAUSED_DEATH, true);
            animal.hurt(level.damageSources().generic(), damage);
            if (!animal.isAlive()) {
                return;
            }
            data.putBoolean(ANIMAL_BLEED_CAUSED_DEATH, false);
            int interval = Math.max(60,
                    (CombatBloodConfig.ANIMAL_BLEED_DAMAGE_INTERVAL_SECONDS.get() - severity * 2) * 20);
            data.putInt(ANIMAL_BLEED_DAMAGE_TICKS, interval);
        } else {
            data.putInt(ANIMAL_BLEED_DAMAGE_TICKS, damageCooldown - 10);
        }

        remaining = Math.max(0, remaining - 10);
        if (remaining == 0) {
            // A critical wound that has not killed the animal yet becomes fatal at the end
            // of the configured blood-loss period. Lesser wounds leave a weakened survivor.
            if (severity >= 3 && animal.isAlive()) {
                data.putBoolean(ANIMAL_BLEED_CAUSED_DEATH, true);
                animal.hurt(level.damageSources().generic(), Math.max(1.0F, animal.getHealth() + 1.0F));
                if (!animal.isAlive()) {
                    return;
                }
                data.putBoolean(ANIMAL_BLEED_CAUSED_DEATH, false);
            }
            data.remove(ANIMAL_BLEED_OUT_TICKS);
            data.remove(ANIMAL_BLEED_OUT_TOTAL);
            data.remove(ANIMAL_BLEED_DAMAGE_TICKS);
            if (data.getInt(BLEED_TICKS) <= 10) {
                data.remove(BLEED_SEVERITY);
            }
        } else {
            data.putInt(ANIMAL_BLEED_OUT_TICKS, remaining);
        }
    }

    private static int getWoundPattern(int severity, boolean fatal, ServerLevel level) {
        int tier = fatal ? 2 : Math.max(0, Math.min(1, severity - 1));
        return tier * 8 + level.random.nextInt(8);
    }

    private static void tickAnimalAdrenaline(Animal animal, CompoundTag data) {
        int remaining = data.getInt(ANIMAL_ADRENALINE_TICKS);
        if (remaining <= 0) return;
        if (CombatBloodConfig.ANIMAL_FLEEING.get()) {
            animal.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 1, true, false, false));
        }
        data.putInt(ANIMAL_ADRENALINE_TICKS, Math.max(0, remaining - 10));
    }

    private static void startAnimalPanic(Animal animal, DamageSource source, int severity) {
        CompoundTag data = animal.getPersistentData();
        int durationSeconds = Math.min(60,
                CombatBloodConfig.ANIMAL_FLEE_DURATION_SECONDS.get() * severity);
        data.putInt(PANIC_TICKS, durationSeconds * 20);
        data.putInt(PANIC_SEVERITY, severity);
        if (data.getInt(ANIMAL_ADRENALINE_TICKS) <= 0) {
            data.putInt(ANIMAL_ADRENALINE_TICKS,
                    CombatBloodConfig.ANIMAL_ADRENALINE_DURATION_SECONDS.get() * 20);
        }

        Entity attacker = source.getEntity();
        if (attacker != null && attacker != animal) {
            data.putDouble(THREAT_X, attacker.getX());
            data.putDouble(THREAT_Z, attacker.getZ());
        } else {
            double angle = animal.getRandom().nextDouble() * Math.PI * 2.0D;
            data.putDouble(THREAT_X, animal.getX() - Math.cos(angle));
            data.putDouble(THREAT_Z, animal.getZ() - Math.sin(angle));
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
            data.remove(PANIC_SEVERITY);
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

        int severity = Math.max(1, Math.min(3, data.getInt(PANIC_SEVERITY)));
        double distance = CombatBloodConfig.ANIMAL_FLEE_DISTANCE_BLOCKS.get()
                * (1.0D + 0.20D * (severity - 1));
        double destinationX = animal.getX() + awayX / length * distance;
        double destinationZ = animal.getZ() + awayZ / length * distance;
        animal.getNavigation().moveTo(destinationX, animal.getY(), destinationZ,
                CombatBloodConfig.ANIMAL_FLEE_SPEED.get());
    }

    private static void tickHuntingTracking(ServerPlayer player, ServerLevel level) {
        if (!player.isCrouching()
                || (!player.getMainHandItem().is(Items.SPYGLASS)
                && !player.getOffhandItem().is(Items.SPYGLASS))) {
            return;
        }

        int range = CombatBloodConfig.TRACKING_RANGE_BLOCKS.get();
        Animal nearest = null;
        double nearestDistanceSqr = (double) range * range;

        for (Animal animal : level.getEntitiesOfClass(Animal.class,
                player.getBoundingBox().inflate(range),
                candidate -> candidate.isAlive() && (candidate.getPersistentData().getInt(BLEED_TICKS) > 0
                        || candidate.getPersistentData().getInt(ANIMAL_BLEED_OUT_TICKS) > 0))) {
            double distanceSqr = player.distanceToSqr(animal);
            if (distanceSqr < nearestDistanceSqr) {
                nearestDistanceSqr = distanceSqr;
                nearest = animal;
            }
        }

        if (nearest == null) {
            return;
        }

        Vec3 offset = nearest.position().subtract(player.position());
        int directionIndex = Math.floorMod(
                (int) Math.round(Math.atan2(offset.z, offset.x) / (Math.PI / 4.0D)), 8);
        String[] directions = {
                "east", "south_east", "south", "south_west",
                "west", "north_west", "north", "north_east"
        };

        CompoundTag targetData = nearest.getPersistentData();
        int remainingTicks = Math.max(targetData.getInt(BLEED_TICKS),
                targetData.getInt(ANIMAL_BLEED_OUT_TICKS));
        String freshness = remainingTicks >= 240 ? "fresh" : remainingTicks >= 100 ? "warm" : "fading";
        int distance = (int) Math.round(Math.sqrt(nearestDistanceSqr));
        int bleedTotal = Math.max(1, targetData.getInt(ANIMAL_BLEED_OUT_TOTAL));
        double bleedProgress = targetData.getInt(ANIMAL_BLEED_OUT_TICKS) > 0
                ? 1.0D - targetData.getInt(ANIMAL_BLEED_OUT_TICKS) / (double) bleedTotal : 0.0D;
        String condition = bleedProgress >= 0.65D ? "critical"
                : bleedProgress >= 0.25D ? "weakening" : "wounded";

        player.displayClientMessage(Component.translatable(
                "combatblood.tracking.result",
                Component.translatable("combatblood.direction." + directions[directionIndex]),
                distance,
                Component.translatable("combatblood.tracking.freshness." + freshness),
                Component.translatable("combatblood.tracking.condition." + condition)
        ), true);
    }
}
