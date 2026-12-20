package com.makar.combatblood.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class CombatBloodConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue BLOOD_PARTICLES = BUILDER
            .comment("Show red impact and wound particles.")
            .define("bloodParticles", true);

    public static final ForgeConfigSpec.IntValue IMPACT_PARTICLE_COUNT = BUILDER
            .comment("Number of particles emitted by a normal hit.")
            .defineInRange("impactParticleCount", 10, 1, 40);

    public static final ForgeConfigSpec.BooleanValue SCREEN_BLOOD_EFFECT = BUILDER
            .comment("Show brief blood droplets on the HUD when the player is hurt.")
            .define("screenBloodEffect", true);

    public static final ForgeConfigSpec.BooleanValue GROUND_STAINS = BUILDER
            .comment("Place temporary blood marks on solid ground.")
            .define("groundStains", true);

    public static final ForgeConfigSpec.BooleanValue WALL_STAINS = BUILDER
            .comment("Place a temporary blood decal on a nearby wall behind a hit entity.")
            .define("wallStains", true);

    public static final ForgeConfigSpec.IntValue STAIN_LIFETIME_SECONDS = BUILDER
            .comment("How long a ground or wall blood mark remains, in seconds.")
            .defineInRange("stainLifetimeSeconds", 8, 1, 60);

    public static final ForgeConfigSpec.DoubleValue BLOOD_TRAIL_INTERVAL_BLOCKS = BUILDER
            .comment("Base distance an injured entity must move before leaving another ground mark.")
            .defineInRange("bloodTrailIntervalBlocks", 1.5D, 0.5D, 6.0D);

    public static final ForgeConfigSpec.DoubleValue HEADSHOT_VISUAL_MULTIPLIER = BUILDER
            .comment("Visual particle multiplier for upper-zone TaCZ bullet hits. TaCZ already applies its own damage multiplier.")
            .defineInRange("headshotVisualMultiplier", 2.0D, 1.0D, 4.0D);

    public static final ForgeConfigSpec.BooleanValue WOUND_TRAILS = BUILDER
            .comment("Wounded living entities leave a trail while moving.")
            .define("woundTrails", true);

    public static final ForgeConfigSpec.IntValue BLEED_DURATION_SECONDS = BUILDER
            .comment("Base duration of the visible wound trail after a hit, in seconds.")
            .defineInRange("bleedDurationSeconds", 25, 5, 120);

    public static final ForgeConfigSpec.BooleanValue ANIMAL_FLEEING = BUILDER
            .comment("Animals attempt to run away for a while after being hurt.")
            .define("animalFleeing", true);

    public static final ForgeConfigSpec.DoubleValue ANIMAL_FLEE_SPEED = BUILDER
            .comment("Navigation speed used by fleeing animals.")
            .defineInRange("animalFleeSpeed", 1.35D, 0.5D, 3.0D);

    public static final ForgeConfigSpec.IntValue ANIMAL_FLEE_DURATION_SECONDS = BUILDER
            .comment("Base time an animal remains frightened after a hit. Severe wounds extend it.")
            .defineInRange("animalFleeDurationSeconds", 12, 2, 60);

    public static final ForgeConfigSpec.DoubleValue ANIMAL_FLEE_DISTANCE_BLOCKS = BUILDER
            .comment("Base distance an animal tries to get from the attacker.")
            .defineInRange("animalFleeDistanceBlocks", 20.0D, 8.0D, 48.0D);

    public static final ForgeConfigSpec.BooleanValue ANIMAL_INJURY_FATIGUE = BUILDER
            .comment("Wounded animals are slightly slower while their blood trail is active.")
            .define("animalInjuryFatigue", true);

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
