# Combat Blood: Realistic Combat & Hunting

Standalone Forge mod for **Minecraft 1.20.1**, **Forge 47.2.0**, and **Java 17**.

## Current milestone: 0.2.0 — Blood overhaul

- Replaced the three repeated red decals with a 128×128 pixel-art atlas containing **24 distinct splatter patterns** in small, medium, and large groups.
- Blood decals store their own RGB color and creation time. Fresh stains are brighter; older stains darken as they dry.
- Blood volume now scales with damage. Strong hits spread into adjacent floor blocks; very heavy hits and explosion deaths can leave pools across as many as 12 blocks by default.
- Endermen and the Ender Dragon leave purple blood; Creepers and Slimes leave green; Blazes and Magma Cubes orange; Wardens and Guardians blue; Wither creatures near-black; spiders amber. Iron and snow golems do not bleed.
- Wounded mobs emit small colored drops from several points around their body, so the blood effect appears attached to the creature rather than only at its feet.
- Wounded creatures leave more varied trails as they move. Their stains remain for **60 seconds by default**, making it practical to follow animals while hunting.
- Walking into a blood pool gives the player a limited trail of **12 footprints** by default. The trail stops when the counter is exhausted.
- Looking at a stain displays its freshness and age in the HUD. Crouch + right-click on a stain also displays the inspection message.
- The previous TaCZ handling, native TaCZ headshot damage, animal fleeing, spyglass tracking, and screen damage overlay remain.
- TaCZ is **not** a required dependency. Without it, normal Forge hit effects and hunting behavior still work.

## Configuration

The common config is generated at `config/combatblood-common.toml`. This release exposes the blood amount multiplier, maximum pool size, explosion splatter, creature-specific colors, stain lifetime, footprint count and interval, body drops, inspection hint, wound trails, animal fleeing, and tracking options.

The default stain lifetime is 60 seconds (configurable from 5 to 600 seconds). A large pool can occupy up to 12 adjacent blocks (configurable from 1 to 25).

## Build

Run `gradle build` with JDK 17 and Gradle 8.1.1 or use the **Build Combat Blood** GitHub Actions workflow. The workflow uploads the compiled JAR as the `combat-blood-0.2.0` artifact.

For multiplayer, install the mod on both the server and each client.

## Known limitations

The current body effect uses small particles close to the mob model; it does not repaint the entity's skin or armor texture. A full ragdoll system, true limb severing, and per-limb melee hitboxes are still not part of this release. These need a dedicated model/animation layer and in-game compatibility testing.
