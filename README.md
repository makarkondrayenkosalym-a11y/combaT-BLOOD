# Combat Blood: Realistic Combat & Hunting

Standalone Forge mod for **Minecraft 1.20.1**, **Forge 47.2.0**, and **Java 17**.

## Current milestone: 0.1.1

- Red impact particles on hits and a larger effect when a living entity dies.
- TaCZ bullet hits are identified through the optional `tacz:bullets` damage-type tag.
- Environmental damage such as fire, falls, drowning, and poison does not create visible blood effects.
- TaCZ hits in the upper head zone receive a configurable damage multiplier and a small critical-hit visual.
- Temporary blood marks on solid ground and wall decals when a nearby surface is behind the wounded entity. Both disappear automatically after the configured lifetime.
- Three pixel-art blood mark variants are selected at random, so trails do not look like a repeated stamp.
- Wounded living entities leave particles and ground marks while moving.
- Animals remember the direction of the threat and keep trying to escape for a configurable time instead of receiving only one flee command.
- Wounded animals become slightly slower while bleeding, making the trail easier to follow without freezing them in place.
- TaCZ is **not** a required dependency. Without it, normal Forge hit effects and hunting behavior still work.

## Configuration

The common config is generated at `config/combatblood-common.toml`.

| Option | Default | Description |
|---|---:|---|
| `bloodParticles` | `true` | Impact and wound particles |
| `impactParticleCount` | `10` | Particles on an ordinary hit |
| `groundStains` | `true` | Temporary ground marks |
| `wallStains` | `true` | Temporary wall decals behind hit entities |
| `stainLifetimeSeconds` | `8` | Mark lifetime (1–60 seconds) |
| `bloodTrailIntervalBlocks` | `1.5` | Distance between trail marks |
| `headshotMultiplier` | `1.8` | TaCZ bullet headshot damage multiplier |
| `woundTrails` | `true` | Wound trails while entities move |
| `bleedDurationSeconds` | `25` | Duration of a wound trail |
| `animalFleeing` | `true` | Animals try to escape after being hit |
| `animalFleeSpeed` | `1.35` | Flee navigation speed |
| `animalFleeDurationSeconds` | `12` | How long an animal remains frightened |
| `animalFleeDistanceBlocks` | `20` | How far the animal tries to escape |
| `animalInjuryFatigue` | `true` | Slight slowdown while an animal is bleeding |

## Build

Run `gradle build` with JDK 17 and Gradle 8.1.1 or use the **Build Combat Blood** GitHub Actions workflow. The workflow uploads the compiled JAR as the `combat-blood-0.1.1` artifact.

For multiplayer, install the mod on both the server and each client.

## Planned follow-ups

Dedicated limb damage/visuals, more detailed hit zones for melee weapons, and ragdoll-style death animation are not part of this milestone yet. They will be considered after more in-game testing.
