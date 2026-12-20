# Combat Blood: Realistic Combat & Hunting

Standalone Forge mod for **Minecraft 1.20.1**, **Forge 47.2.0**, and **Java 17**.

## Current milestone: 0.1.0

- Red impact particles on hits and a larger effect when a living entity dies.
- Temporary, flat blood marks on solid ground. Marks disappear automatically after the configured lifetime.
- Wounded living entities leave a trail of ground marks while moving.
- Animals attempt to flee after being hurt, making it possible to follow their trail.
- Optional TaCZ recognition: the mod checks TaCZ's `tacz:bullets` damage-type tag and applies a configurable headshot multiplier when the projectile position is in the upper head zone.
- TaCZ is **not** a required dependency. Without it, normal Forge damage effects and hunting behavior still work.

## Configuration

The common config is generated at `config/combatblood-common.toml`.

| Option | Default | Description |
|---|---:|---|
| `bloodParticles` | `true` | Impact and wound particles |
| `groundStains` | `true` | Temporary ground marks |
| `stainLifetimeSeconds` | `8` | Mark lifetime (1–60 seconds) |
| `headshotMultiplier` | `1.8` | TaCZ bullet headshot damage multiplier |
| `woundTrails` | `true` | Wound trails while entities move |
| `bleedDurationSeconds` | `25` | Duration of a wound trail |
| `animalFleeing` | `true` | Animals try to escape after being hit |
| `animalFleeSpeed` | `1.35` | Flee navigation speed |

## Build

Run `gradle build` with JDK 17 and Gradle 8.1.1 or use the **Build Combat Blood** GitHub Actions workflow. The workflow uploads the compiled JAR as an artifact.

For multiplayer, install the mod on both the server and each client.

## Planned follow-ups

Dedicated limb damage/visuals, more detailed hit zones for melee weapons, wall decals, and ragdoll-style death animation are not part of 0.1.0 yet. They will be considered after the first build and in-game tests.
