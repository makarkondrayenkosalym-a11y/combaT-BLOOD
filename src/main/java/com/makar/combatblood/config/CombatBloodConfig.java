package com.makar.combatblood.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class CombatBloodConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue BLOOD_PARTICLES = BUILDER
            .comment("Show red impact and wound particles.")
            .define("bloodParticles", true);

    public static final ForgeConfigSpec.BooleanValue GROUND_STAINS = BUILDER
            .comment("Place temporary blood marks on solid ground.")
            .define("groundStains", true);

    public static final ForgeConfigSpec.IntValue STAIN_LIFETIME_SECONDS = BUILDER
            .comment("How long a ground blood mark remains, in seconds.")
            .defineInRange("stainLifetimeSeconds", 8, 1, 60);

    public static final ForgeConfigSpec.DoubleValue HEADSHOT_MULTIPLIER = BUILDER
            .comment("Damage multiplier for TaCZ bullets that hit the upper head zone.")
            .defineInRange("headshotMultiplier", 1.8D, 1.0D, 4.0D);

    public static final ForgeConfigSpec.BooleanValue WOUND_TRAILS = BUILDER
            .comment("Wounded living entities leave a trail while moving.")
            .define("woundTrails", true);

    public static final ForgeConfigSpec.IntValue BLEED_DURATION_SECONDS = BUILDER
            .comment("Duration of the visible wound trail after a hit, in seconds.")
            .defineInRange("bleedDurationSeconds", 25, 5, 120);

    public static final ForgeConfigSpec.BooleanValue ANIMAL_FLEEING = BUILDER
            .comment("Animals attempt to run away after being hurt.")
            .define("animalFleeing", true);

    public static final ForgeConfigSpec.DoubleValue ANIMAL_FLEE_SPEED = BUILDER
            .comment("Navigation speed used by fleeing animals.")
            .defineInRange("animalFleeSpeed", 1.35D, 0.5D, 3.0D);

    public static final ForgeConfigSpec COMMON_SPEC = BUILDER.build();

    private CombatBloodConfig() {
    }
}
