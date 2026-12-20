package com.makar.combatblood.config;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

public final class CombatBloodConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue BLOOD_PARTICLES = BUILDER
            .comment("Show hit splashes and small drops appearing on wounded creatures.")
            .define("bloodParticles", true);

    public static final ForgeConfigSpec.IntValue IMPACT_PARTICLE_COUNT = BUILDER
            .comment("Base number of particles emitted by a normal hit.")
            .defineInRange("impactParticleCount", 9, 1, 40);

    public static final ForgeConfigSpec.BooleanValue BODY_BLOOD_PARTICLES = BUILDER
            .comment("Occasionally show colored blood drops close to the body of a wounded creature.")
            .define("bodyBloodParticles", true);

    public static final ForgeConfigSpec.BooleanValue SCREEN_BLOOD_EFFECT = BUILDER
            .comment("Show brief blood droplets on the HUD when the player is hurt.")
            .define("screenBloodEffect", true);

    public static final ForgeConfigSpec.BooleanValue GROUND_STAINS = BUILDER
            .comment("Place temporary pixel-art blood decals on solid ground.")
            .define("groundStains", true);

    public static final ForgeConfigSpec.BooleanValue WALL_STAINS = BUILDER
            .comment("Place temporary blood decals on nearby walls.")
            .define("wallStains", true);

    public static final ForgeConfigSpec.IntValue STAIN_LIFETIME_SECONDS = BUILDER
            .comment("How long ground and wall stains remain. Long enough to follow animal trails.")
            .defineInRange("stainLifetimeSeconds", 300, 120, 1800);

    public static final ForgeConfigSpec.DoubleValue BLOOD_AMOUNT_MULTIPLIER = BUILDER
            .comment("Scales the amount and area of blood left by hits.")
            .defineInRange("bloodAmountMultiplier", 1.0D, 0.25D, 4.0D);

    public static final ForgeConfigSpec.IntValue MAX_PUDDLE_BLOCKS = BUILDER
            .comment("Maximum number of adjacent blocks a large blood pool can occupy.")
            .defineInRange("maxPuddleBlocks", 16, 13, 64);

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_SPLATTER = BUILDER
            .comment("Large multi-block blood bursts when an entity is killed by an explosion.")
            .define("explosionSplatter", true);

    public static final ForgeConfigSpec.BooleanValue COLORED_BLOOD = BUILDER
            .comment("Use creature-specific blood colors (Endermen purple, Creepers green, etc.).")
            .define("coloredBlood", true);

    public static final ForgeConfigSpec.DoubleValue BLOOD_TRAIL_INTERVAL_BLOCKS = BUILDER
            .comment("Distance an injured creature must move before leaving another blood mark.")
            .defineInRange("bloodTrailIntervalBlocks", 0.70D, 0.25D, 1.0D);

    public static final ForgeConfigSpec.DoubleValue HEADSHOT_VISUAL_MULTIPLIER = BUILDER
            .comment("Visual particle multiplier for TaCZ headshots. TaCZ applies its own damage multiplier.")
            .defineInRange("headshotVisualMultiplier", 2.0D, 1.0D, 4.0D);

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SHOTGUN_GUN_IDS = BUILDER
            .comment("TaCZ gun IDs treated as shotguns for special headshot effects. You can add IDs from other gun packs.")
            .defineList("shotgunGunIds", List.of(
                    "tacz:aa12", "tacz:db_long", "tacz:db_short", "tacz:m870",
                    "tacz:spas_12", "tacz:m1014", "tacz:m1897"
            ), value -> value instanceof String);

    public static final ForgeConfigSpec.DoubleValue SHOTGUN_HEADSHOT_VISUAL_MULTIPLIER = BUILDER
            .comment("Extra visual multiplier for shotgun headshots. Does not change weapon damage.")
            .defineInRange("shotgunHeadshotVisualMultiplier", 2.4D, 1.0D, 5.0D);

    public static final ForgeConfigSpec.DoubleValue SHOTGUN_HEADSHOT_POOL_MULTIPLIER = BUILDER
            .comment("Extra size multiplier for blood pools caused by shotgun headshots.")
            .defineInRange("shotgunHeadshotPoolMultiplier", 3.5D, 1.0D, 8.0D);

    public static final ForgeConfigSpec.IntValue SHOTGUN_HEADSHOT_EXTRA_PARTICLES = BUILDER
            .comment("Additional outward blood particles for a shotgun headshot.")
            .defineInRange("shotgunHeadshotExtraParticles", 36, 4, 100);

    public static final ForgeConfigSpec.BooleanValue WOUND_TRAILS = BUILDER
            .comment("Wounded living entities leave a trail while moving.")
            .define("woundTrails", true);

    public static final ForgeConfigSpec.IntValue BLEED_DURATION_SECONDS = BUILDER
            .comment("Base duration of an active wound trail.")
            .defineInRange("bleedDurationSeconds", 180, 60, 600);

    public static final ForgeConfigSpec.IntValue BLEED_POOL_GROWTH_INTERVAL_SECONDS = BUILDER
            .comment("Seconds between growth steps for the blood pool under a wounded stationary entity.")
            .defineInRange("bleedPoolGrowthIntervalSeconds", 3, 1, 15);

    public static final ForgeConfigSpec.BooleanValue PLAYER_BLOODY_FOOTPRINTS = BUILDER
            .comment("Walking through a blood pool gives the player a limited trail of bloody footprints.")
            .define("playerBloodyFootprints", true);

    public static final ForgeConfigSpec.IntValue PLAYER_FOOTPRINT_COUNT = BUILDER
            .comment("Number of footprints left after stepping in blood.")
            .defineInRange("playerFootprintCount", 12, 1, 24);

    public static final ForgeConfigSpec.IntValue PLAYER_FOOTPRINT_INTERVAL_TICKS = BUILDER
            .comment("Ticks between each footprint while the player is walking.")
            .defineInRange("playerFootprintIntervalTicks", 5, 2, 20);

    public static final ForgeConfigSpec.BooleanValue BLOOD_INSPECTION_HINT = BUILDER
            .comment("Show age and freshness when looking at a blood stain.")
            .define("bloodInspectionHint", true);

    public static final ForgeConfigSpec.BooleanValue ANIMAL_FLEEING = BUILDER
            .comment("Animals attempt to run away for a while after being hurt.")
            .define("animalFleeing", true);

    public static final ForgeConfigSpec.DoubleValue ANIMAL_FLEE_SPEED = BUILDER
            .comment("Navigation speed used by fleeing animals.")
            .defineInRange("animalFleeSpeed", 1.55D, 1.45D, 3.0D);

    public static final ForgeConfigSpec.IntValue ANIMAL_ADRENALINE_DURATION_SECONDS = BUILDER
            .comment("Seconds an animal gets a strong escape burst immediately after being wounded.")
            .defineInRange("animalAdrenalineDurationSeconds", 12, 5, 30);

    public static final ForgeConfigSpec.BooleanValue VANILLA_HUNTING_HEALTH_BOOST = BUILDER
            .comment("Give vanilla cows, sheep and pigs more health for hunting gameplay.")
            .define("vanillaHuntingHealthBoost", true);

    public static final ForgeConfigSpec.IntValue VANILLA_HUNTING_ANIMAL_HEALTH = BUILDER
            .comment("Maximum health for vanilla cows, sheep and pigs.")
            .defineInRange("vanillaHuntingAnimalHealth", 40, 10, 100);

    public static final ForgeConfigSpec.IntValue ANIMAL_FLEE_DURATION_SECONDS = BUILDER
            .comment("Base time an animal remains frightened after a hit. Severe wounds extend it.")
            .defineInRange("animalFleeDurationSeconds", 30, 25, 60);

    public static final ForgeConfigSpec.DoubleValue ANIMAL_FLEE_DISTANCE_BLOCKS = BUILDER
            .comment("Base distance the animal tries to get from the attacker.")
            .defineInRange("animalFleeDistanceBlocks", 20.0D, 8.0D, 48.0D);

    public static final ForgeConfigSpec.BooleanValue ANIMAL_INJURY_FATIGUE = BUILDER
            .comment("Wounded animals gradually slow down as blood loss progresses.")
            .define("animalInjuryFatigue", true);

    public static final ForgeConfigSpec.BooleanValue ANIMAL_BLEED_OUT = BUILDER
            .comment("Animals lose health over time after being wounded. Severe wounds can become fatal.")
            .define("animalBleedOut", true);

    public static final ForgeConfigSpec.IntValue ANIMAL_BLEED_OUT_DURATION_SECONDS = BUILDER
            .comment("Maximum time an animal remains in the blood-loss state before a severe wound becomes fatal.")
            .defineInRange("animalBleedOutDurationSeconds", 75, 20, 240);

    public static final ForgeConfigSpec.IntValue ANIMAL_BLEED_DAMAGE_INTERVAL_SECONDS = BUILDER
            .comment("Base interval between blood-loss damage ticks. Severe wounds shorten this interval.")
            .defineInRange("animalBleedDamageIntervalSeconds", 10, 4, 30);

    public static final ForgeConfigSpec.DoubleValue ANIMAL_BLEED_DAMAGE_AMOUNT = BUILDER
            .comment("Base health damage applied by blood loss. Wound severity scales this amount.")
            .defineInRange("animalBleedDamageAmount", 0.75D, 0.1D, 3.0D);

    public static final ForgeConfigSpec.BooleanValue HUNTING_TRACKING = BUILDER
            .comment("Allow tracking nearby wounded animals while crouching with a spyglass.")
            .define("huntingTracking", true);

    public static final ForgeConfigSpec.IntValue TRACKING_RANGE_BLOCKS = BUILDER
            .comment("Maximum distance for the spyglass blood-tracking hint.")
            .defineInRange("trackingRangeBlocks", 36, 8, 96);

    public static final ForgeConfigSpec COMMON_SPEC = BUILDER.build();

    private CombatBloodConfig() {
    }
}
