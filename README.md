# Combat Blood: Realistic Combat & Hunting

Standalone Forge mod for **Minecraft 1.20.1**, **Forge 47.2.0**, and **Java 17**.

## Current milestone: 0.1.2

- Red impact particles on hits and a larger death burst.
- Hit severity scales the visible impact, wound duration, and blood-trail density.
- TaCZ bullet hits are identified through the optional `tacz:bullets` damage-type tag.
- TaCZ applies its own configured headshot damage multiplier; Combat Blood adds a stronger configurable particle burst and a critical-hit visual without multiplying the damage a second time.
- Environmental damage such as fire, falls, drowning, and poison does not create visible world blood effects.
- Temporary blood marks on solid ground and directional wall decals when a nearby solid surface is behind the wounded entity.
- Three pixel-art blood mark variants are selected at random.
- Wounded living entities leave configurable particles and ground marks while moving; severe wounds leave denser trails for longer.
- Animals remember the direction of the threat and keep trying to escape. Stronger wounds extend their panic and escape distance.
- Wounded animals become slightly slower while bleeding, but are not immobilized.
- When the player is hurt, a brief pixel-style blood droplet overlay appears around the screen edges. It does not cover the crosshair.
- **Hunting tracking:** crouch while holding a spyglass in either hand. The action bar reports the direction, approximate distance, and freshness of the nearest wounded animal.
- TaCZ is **not** a required dependency. Without it, normal Forge hit effects and hunting behavior still work.

## Configuration

The common config is generated at `config/combatblood-common.toml`.

| Option | Default | Description |
|---|---:|---|
| `bloodParticles` | `true` | Impact and wound particles |
| `impactParticleCount` | `10` | Base particles on an ordinary hit |
| `screenBloodEffect` | `true` | Screen droplets when the player is hurt |
| `groundStains` | `true` | Temporary ground marks |
| `wallStains` | `true` | Temporary wall decals behind hit entities |
| `stainLifetimeSeconds` | `8` | Mark lifetime (1–60 seconds) |
| `bloodTrailIntervalBlocks` | `1.5` | Base distance between trail marks; severity shortens it |
| `headshotVisualMultiplier` | `2.0` | Extra visual particles for upper-zone TaCZ bullet hits |
| `woundTrails` | `true` | Wound trails while entities move |
| `bleedDurationSeconds` | `25` | Base duration of a wound trail |
| `animalFleeing` | `true` | Animals try to escape after being hit |
| `animalFleeSpeed` | `1.35` | Flee navigation speed |
| `animalFleeDurationSeconds` | `12` | Base time an animal remains frightened |
| `animalFleeDistanceBlocks` | `20` | Base distance the animal tries to escape |
| `animalInjuryFatigue` | `true` | Slight slowdown while an animal is bleeding |
| `huntingTracking` | `true` | Spyglass tracking while crouching |
| `trackingRangeBlocks` | `36` | Maximum distance for the tracking hint |

## Build

Run `gradle build` with JDK 17 and Gradle 8.1.1 or use the **Build Combat Blood** GitHub Actions workflow. The workflow uploads the compiled JAR as the `combat-blood-0.1.2` artifact.

For multiplayer, install the mod on both the server and each client.

## Follow-up work

A full ragdoll system, true limb severing, and per-limb melee hitboxes are not part of this milestone. They need a dedicated model/animation layer and in-game compatibility testing; they are not simulated by misleading particle-only effects.
