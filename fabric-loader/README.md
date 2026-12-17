# Lycanites Reborn Fabric 1.21.1

Build from this directory with Java 21, Gradle 9.6.0 and Python 3.10+ on PATH.
Run `gradle build` then `python3 src/test/verify_wild.py` to check the packaged
meshes, animation channels, item models, translations, recipes and pool tags.
Run `gradle runClient -PverifyCreatures` to load each mesh, check spawn egg
bindings and baked item models, then exit the development client.

## Creature catalog

The generateCreatures task reads the original creature definitions and Blockbench projects. Fear is a dummy, and Concapede Segment belongs to a parent creature.
Neither receives an egg. The generated registry supplies 117 regular species
and four Royal variants, plus four Void and three Nether variants.
The three dedicated wild entities bring the total to 131.
Changing registered species requires rebuilding the mod on both sides.

The original rigs use basic land, air and water movement and procedural poses.
They still need species-specific AI, attacks, resource layers and balancing.
The health cap for catalog creatures is 1024. The catalog does not add
natural spawns. Royal Apollyon uses a separate mesh at twice the normal scale.
Royal Grue, Silex and Spriggan have separate meshes. Edit grue_royal,
silex_royal and spriggan_royal_glow in Blockbench. The aura preview uses
additional additive texture layers outside the current game renderer.

## Wild models and creative inventory

Edit the three `../blockbench/*_wild.bbmodel` projects. The Fabric renderer
supports their free-format bone hierarchy, triangles and quads, two identical
palette images (the second is full-bright), and numeric position, rotation
and scale tracks. It interpolates keys linearly. Mesh origins may differ from
the parent bone. Bake any static rotations into vertices before export.

For a visual check, open a creative world, search for Lycanites Reborn and
place a Silex in water. Watch the fin rays during swimming and the tail while
stationary. Spawn a Spriggan and Grue on land. Check for independent root and
finger motion, then switch to survival and hit each mob to trigger retaliation.
The tab should show 178 entries including 131 spawn eggs and 40 foods.

### Dark Healer

The server creates `config/lycanites-reborn/dark_healer.json` on first world start.
Set `chancePercent` to an integer from 0 to 100 and restart the server or reopen
the single-player world. The default is 100. Invalid configuration logs an error
and falls back to 100. A failed roll delays another attempt for that player by
1,200 game ticks (60 seconds at 20 TPS).

At 0%, ordinary help stops. One emergency rescue remains available across all
players and dimensions of each saved world. Reopening the world or toggling the
setting does not reset this allowance. Permanent departure takes priority.

The healer checks for recent damage, nearby pursuers or an active hazard.
A crisis qualifies at 3 effective HP or less, at up to 18% health, or at up to
32% with a hazard, three pursuers or 8 recent damage. Absorption counts toward
effective HP. This is reactive assistance and cannot prevent a lethal single hit.

## Fabric CI and releases

GitHub Actions runs the Fabric build, the Java tests and the packaged resource checks on pushes and pull requests. To reproduce these checks from the repository root with Java 21, Gradle 9.6.0 and Python 3, run

```sh
gradle -p fabric-loader build
python3 fabric-loader/src/test/verify_wild.py
```

Each verified push to `main` creates a new tag at the tested commit and publishes the Fabric JAR and `SHA256SUMS` to GitHub Releases. Other branches, pull requests and manual runs only run checks.

The `mod_version` property in `fabric-loader/gradle.properties` selects the release series. With `0.1.0-alpha`, the first tag is `v0.1.0-alpha.1`, followed by `v0.1.0-alpha.2` and so on. These are marked as prereleases. A stable base such as `0.1.0` increments the patch number after the first stable release. CI passes the computed version to Gradle without committing a version bump.

## Kraken client check

Run `gradle -p fabric-loader test runClient -PverifyKraken` with a graphical display. The client creates a separate Creative ocean save under `fabric-loader/run/kraken-ocean`, places the encounter, teleports through the mouth, retreats, returns and defeats the Heart with scripted damage. It checks four advancements and saves screenshots under `screenshots` in that run directory. The client closes after success. This check bypasses natural spawning and does not measure Survival difficulty.
