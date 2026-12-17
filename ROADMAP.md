# Lycanites Reborn roadmap

This roadmap follows the requested phases. Entries move to complete only after implementation and verification.

## Current priorities

1. Finish the animated Blockbench models for all creatures and variants.
2. Implement the Kraken encounter and Wild Healer rescue.
3. Add new drops and update the corresponding loot tables.
4. Add new weapons and ores.
5. Generate biome-specific structures and dungeons.
6. Add a new dimension after core gameplay is stable.
7. Test an optional shader for creatures, dropped items, world lighting and ores across mods.

### Kraken encounter (planned after the standard models)

- Exactly one enormous Kraken per save. It may surface anywhere on water, regardless of biome. Persist its identity and defeat globally across dimensions, chunk unloads and restarts. Relocate the same creature when it resurfaces. Never spawn a second one.
- One shared interior dungeon in a dedicated dimension. Enter through the mouth, cross flooded passages and find the Heart chest. All players share one Heart and encounter state. Persist each player's safe return location across reconnects.
- The giant sea creature reacts to damage without a health pool. Entering either an underwater dungeon or the Kraken awards Holy Diver. Open the chest inside to turn it into the Heart boss. Only killing the Heart defeats the Kraken.
- Award To Die For... (a broken heart over the ocean), followed by One Step Closer (footprints). The alternate spelling To For For... is pending confirmation.
- Award Unholy Confessions on death inside, retreat during combat or leaving an unfinished attempt. Resolve victory before exit checks.
- On a surprise first encounter, Wild Healer can teleport the player to a quiet, safe location once. Persist the rescue per player. Treat rescue separately from abandoning a fight.

### Concepts for later testing

- Place root-covered shrines in forests, flooded observatories on coasts and broken foundries in volcanic areas. Each structure could hold a clue to restoring a dungeon gateway.
- Explore a tidal Lycanite Realm where the water recedes to expose mineral terraces and submerged passages. High water brings aquatic creatures into the ruins. Provide a dry route back to the gateway at both tides.
- Compare [Complementary Reimagined and Unbound](https://www.complementary.dev/shaders/) with Iris in the same scenes. Check Khalk's flames, dropped items, ore visibility, underwater contrast and frame times with and without shaders.

## Phase 1 — Awakening

- [ ] Audit original source, assets, dependencies, and license.
- [ ] Establish Fabric 1.21.1 and Java 21 build.
- [ ] Port registration and common/client separation.
- [ ] Port one original creature with its actual model and animations.
- [ ] Verify client startup, world creation, and dedicated-server startup.
- [ ] Document architecture and port status.

## Phase 2 — Resurrection

- [ ] Port original creatures, variants, attributes, and spawn conditions.
- [ ] Port taming, pets, mounts, summoning, and soul progression.
- [ ] Port bestiary and gradual creature discovery.
- [ ] Port original equipment, equipment parts, consumables, and recipes.
- [ ] Replace prototype geometry with creature-specific models and animations.

## Phase 3 — Beyond the Abyss

- [ ] Port dungeons, structures, and existing world-generation mechanics.
- [ ] Add the planned new creatures, materials, and modular dungeon pieces.

## Phase 4 — Arcane Evolution

- [ ] Port and expand staffs, elemental interactions, and modular equipment.
- [ ] Add data-driven recipes, progression, and crafting stations.

## Phase 5 — Age of Nightmares

- [ ] Add new bosses and global events.
- [ ] Add configurable new biomes and structures.
- [ ] Prototype the Lycanite Realm after core gameplay is stable.

## Phase 6 — Reborn

- [ ] Profile and optimize client and server performance.
- [ ] Balance content and test compatibility.
- [ ] Complete localization and documentation.
- [ ] Prepare a release only after license and distribution rights are resolved.
