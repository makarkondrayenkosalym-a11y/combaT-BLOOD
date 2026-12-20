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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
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

    private CombatEvents() {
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
        boolean headshot = taczBullet && isHeadshot(source, victim);
        // TaCZ has already applied its native headshot multiplier before LivingHurtEvent.
        // Combat Blood intentionally changes visuals only, never bullet damage.
        float scaledDamage = event.getAmount() * CombatBloodConfig.BLOOD_AMOUNT_MULTIPLIER.get().floatValue();
        int hitSeverity = getHitSeverity(scaledDamage);
        CompoundTag data = victim.getPersistentData();
        int severity = Math.min(3, Math.max(data.getInt(BLEED_SEVERITY), hitSeverity));

        double impactY = getImpactY(source, victim);
        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            int particleCount = CombatBloodConfig.IMPACT_PARTICLE_COUNT.get() * severity;
            if (headshot) {
                particleCount = Math.round(particleCount
                        * CombatBloodConfig.HEADSHOT_VISUAL_MULTIPLIER.get().floatValue());
            }
            spawnImpact(level, victim, impactY, Math.min(60, particleCount), bloodColor);
            if (headshot) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                        victim.getX(), impactY, victim.getZ(), 5,
                        0.18D, 0.12D, 0.18D, 0.08D);
            }
        }

        if (CombatBloodConfig.WOUND_TRAILS.get()) {
            int baseTicks = CombatBloodConfig.BLEED_DURATION_SECONDS.get() * 20;
            int woundTicks = Math.min(baseTicks * 2, baseTicks + (baseTicks / 4) * (severity - 1));
            data.putInt(BLEED_TICKS, Math.max(data.getInt(BLEED_TICKS), woundTicks));
            data.putInt(BLEED_SEVERITY, severity);

            Vec3 position = victim.position();
            data.putDouble(LAST_BLEED_X, position.x);
            data.putDouble(LAST_BLEED_Y, position.y);
            data.putDouble(LAST_BLEED_Z, position.z);
        }

        placeBloodPool(level, victim.blockPosition(), event.getAmount(), bloodColor, false);
        placeWallStain(level, victim, source, bloodColor, getPattern(scaledDamage));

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
            if (CombatBloodConfig.ANIMAL_FLEEING.get()) {
                tickAnimalPanic(animal, data);
            } else if (data.getInt(PANIC_TICKS) > 0) {
                data.remove(PANIC_TICKS);
                data.remove(PANIC_SEVERITY);
                data.remove(THREAT_X);
                data.remove(THREAT_Z);
                animal.getNavigation().stop();
            }
        }

        if (!CombatBloodConfig.WOUND_TRAILS.get()) {
            data.remove(BLEED_TICKS);
            data.remove(BLEED_SEVERITY);
            return;
        }

        int remaining = data.getInt(BLEED_TICKS);
        if (remaining <= 0) {
            data.remove(BLEED_SEVERITY);
            return;
        }

        int severity = Math.max(1, Math.min(3, data.getInt(BLEED_SEVERITY)));
        data.putInt(BLEED_TICKS, Math.max(0, remaining - 10));

        if (entity instanceof Animal animal && CombatBloodConfig.ANIMAL_INJURY_FATIGUE.get()) {
            animal.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    25, 0, true, false, false));
        }

        int bloodColor = getBloodColor(entity);
        if (bloodColor >= 0 && CombatBloodConfig.BLOOD_PARTICLES.get()
                && CombatBloodConfig.BODY_BLOOD_PARTICLES.get()) {
            emitBodyBlood(level, entity, bloodColor, severity);
        }

        Vec3 current = entity.position();
        Vec3 last = new Vec3(
                data.getDouble(LAST_BLEED_X),
                data.getDouble(LAST_BLEED_Y),
                data.getDouble(LAST_BLEED_Z)
        );

        double trailInterval = Math.max(0.5D,
                CombatBloodConfig.BLOOD_TRAIL_INTERVAL_BLOCKS.get() / (0.85D + severity * 0.12D));
        if (current.distanceToSqr(last) >= trailInterval * trailInterval) {
            int pattern = (severity - 1) * 8 + level.random.nextInt(8);
            placeSingleGroundStain(level, entity.blockPosition(), bloodColor, pattern);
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

        int bloodColor = getBloodColor(entity);
        if (bloodColor < 0) {
            return;
        }

        boolean explosion = isExplosiveDamage(event.getSource());
        int severity = Math.max(1, Math.min(3, entity.getPersistentData().getInt(BLEED_SEVERITY)));
        if (CombatBloodConfig.BLOOD_PARTICLES.get()) {
            spawnImpact(level, entity, entity.getY() + entity.getBbHeight() * 0.45D,
                    explosion ? 48 : 14 + severity * 6, bloodColor);
        }

        float deathAmount = explosion ? 40.0F : Math.max(5.0F, severity * 4.5F);
        placeBloodPool(level, entity.blockPosition(), deathAmount, bloodColor, explosion);
        placeWallStain(level, entity, event.getSource(), bloodColor, getPattern(deathAmount));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.level().isClientSide || !CombatBloodConfig.PLAYER_BLOODY_FOOTPRINTS.get()) {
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
        int pattern = player.level().random.nextInt(8);
        if (placeSingleGroundStain((ServerLevel) player.level(), footprintPos,
                data.getInt(FOOTPRINT_COLOR), pattern)) {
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
            long age = stain.getAgeSeconds(event.getLevel());
            Component freshness = Component.translatable(
                    "combatblood.stain.freshness." + stain.getFreshnessKey(event.getLevel()));
            event.getEntity().displayClientMessage(
                    Component.translatable("combatblood.stain.inspect", freshness, age), true);
        }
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
        return source.is(TACZ_BULLETS)
                || source.getEntity() != null
                || source.getDirectEntity() != null;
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
                                       int color, boolean explosion) {
        if (!CombatBloodConfig.GROUND_STAINS.get()) {
            return;
        }

        float amount = damage * CombatBloodConfig.BLOOD_AMOUNT_MULTIPLIER.get().floatValue();
        int tier = getHitSeverity(amount);
        int blocks = 1 + Math.max(0, (int) Math.floor(amount / 5.0F) - 1);
        if (explosion && CombatBloodConfig.EXPLOSION_SPLATTER.get()) {
            blocks = Math.max(blocks, 9);
        }
        blocks = Math.min(blocks, CombatBloodConfig.MAX_PUDDLE_BLOCKS.get());

        List<BlockPos> placed = new ArrayList<>();
        int firstPattern = (tier - 1) * 8 + level.random.nextInt(8);
        if (placeSingleGroundStain(level, center, color, firstPattern)) {
            placed.add(center.immutable());
        }

        int attempts = Math.max(10, blocks * 8);
        while (placed.size() < blocks && attempts-- > 0) {
            BlockPos anchor = placed.isEmpty() ? center : placed.get(level.random.nextInt(placed.size()));
            Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(level.random);
            BlockPos candidate = anchor.relative(direction);
            if (explosion && level.random.nextBoolean()) {
                Direction second = Direction.Plane.HORIZONTAL.getRandomDirection(level.random);
                candidate = candidate.relative(second);
            }
            int pattern = (tier - 1) * 8 + level.random.nextInt(8);
            if (placeSingleGroundStain(level, candidate, color, pattern)) {
                if (!placed.contains(candidate)) {
                    placed.add(candidate.immutable());
                }
            }
        }
    }

    private static boolean placeSingleGroundStain(ServerLevel level, BlockPos position, int color, int pattern) {
        BlockPos stainPosition = position.immutable();
        BlockPos groundPosition = stainPosition.below();
        BlockState ground = level.getBlockState(groundPosition);
        if (!ground.isFaceSturdy(level, groundPosition, Direction.UP)) {
            return false;
        }

        BlockState current = level.getBlockState(stainPosition);
        if (current.is(ModBlocks.BLOOD_STAIN.get())) {
            int oldPattern = current.getValue(BloodStainBlock.PATTERN);
            int oldTier = oldPattern / 8;
            int newTier = pattern / 8;
            int chosenTier = Math.max(oldTier, newTier);
            int mergedPattern = chosenTier * 8 + level.random.nextInt(8);
            level.setBlock(stainPosition, current.setValue(BloodStainBlock.PATTERN, mergedPattern), 3);
            if (level.getBlockEntity(stainPosition) instanceof BloodStainBlockEntity stain) {
                stain.setBlood(color);
            }
            level.scheduleTick(stainPosition, ModBlocks.BLOOD_STAIN.get(),
                    Math.min(200, CombatBloodConfig.STAIN_LIFETIME_SECONDS.get() * 20));
            return true;
        }

        if (!(current.isAir() || current.canBeReplaced()) || !level.getFluidState(stainPosition).isEmpty()) {
            return false;
        }

        BlockState state = ModBlocks.BLOOD_STAIN.get().defaultBlockState()
                .setValue(BloodStainBlock.PATTERN, Math.floorMod(pattern, 24));
        if (!level.setBlock(stainPosition, state, 3)) {
            return false;
        }
        if (level.getBlockEntity(stainPosition) instanceof BloodStainBlockEntity stain) {
            stain.setBlood(color);
        }
        return true;
    }

    private static void placeWallStain(ServerLevel level, LivingEntity target, DamageSource source,
                                       int color, int pattern) {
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

        Direction wallDirection = Math.abs(away.x) > Math.abs(away.z)
                ? (away.x >= 0.0D ? Direction.EAST : Direction.WEST)
                : (away.z >= 0.0D ? Direction.SOUTH : Direction.NORTH);

        BlockPos stainPosition = target.blockPosition().above();
        BlockPos wallPosition = stainPosition.relative(wallDirection);
        BlockState wall = level.getBlockState(wallPosition);
        if (!wall.isFaceSturdy(level, wallPosition, wallDirection.getOpposite())) {
            return;
        }

        BlockState current = level.getBlockState(stainPosition);
        if (current.is(ModBlocks.BLOOD_WALL_STAIN.get())) {
            int variant = Math.floorMod(pattern + level.random.nextInt(8), 24);
            BlockState updated = current.setValue(BloodWallStainBlock.PATTERN, variant);
            level.setBlock(stainPosition, updated, 3);
            if (level.getBlockEntity(stainPosition) instanceof BloodStainBlockEntity stain) {
                stain.setBlood(color);
            }
            level.scheduleTick(stainPosition, ModBlocks.BLOOD_WALL_STAIN.get(),
                    Math.min(200, CombatBloodConfig.STAIN_LIFETIME_SECONDS.get() * 20));
            return;
        }

        if (!(current.isAir() || current.canBeReplaced()) || !level.getFluidState(stainPosition).isEmpty()) {
            return;
        }

        BlockState stainState = ModBlocks.BLOOD_WALL_STAIN.get().defaultBlockState()
                .setValue(BloodWallStainBlock.FACING, wallDirection)
                .setValue(BloodWallStainBlock.PATTERN, Math.floorMod(pattern + level.random.nextInt(8), 24));
        if (level.setBlock(stainPosition, stainState, 3)
                && level.getBlockEntity(stainPosition) instanceof BloodStainBlockEntity stain) {
            stain.setBlood(color);
        }
    }

    private static void startAnimalPanic(Animal animal, DamageSource source, int severity) {
        CompoundTag data = animal.getPersistentData();
        int durationSeconds = Math.min(60,
                CombatBloodConfig.ANIMAL_FLEE_DURATION_SECONDS.get() * severity);
        data.putInt(PANIC_TICKS, durationSeconds * 20);
        data.putInt(PANIC_SEVERITY, severity);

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
                candidate -> candidate.isAlive() && candidate.getPersistentData().getInt(BLEED_TICKS) > 0)) {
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

        int remainingTicks = nearest.getPersistentData().getInt(BLEED_TICKS);
        String freshness = remainingTicks >= 240 ? "fresh" : remainingTicks >= 100 ? "warm" : "fading";
        int distance = (int) Math.round(Math.sqrt(nearestDistanceSqr));

        player.displayClientMessage(Component.translatable(
                "combatblood.tracking.result",
                Component.translatable("combatblood.direction." + directions[directionIndex]),
                distance,
                Component.translatable("combatblood.tracking.freshness." + freshness)
        ), true);
    }
}
