# Lycanites Reborn

**Minecraft Java 1.21.1 · Fabric · Alpha** &nbsp; | &nbsp; [Русский](README.md)

[Download](https://github.com/p7x-dev/lycanites-reborn/releases) · [Report a bug](https://github.com/p7x-dev/lycanites-reborn/issues) · [Feature status](PORTING_STATUS.md)

![Lycanites Reborn · 133 creatures](blockbench/previews/lycanites-reborn.png)

Magma Silex swim through Nether lava. Void Aegis patrol End cities. Back home, a whirlpool can open in a familiar stretch of river, surrounded by tentacles.

**Lycanites Reborn** is an independent reimagining of the original mod for Fabric. It brings new animated models, regional variants and a single Kraken that carries a dungeon inside its body.

## What's new

| Khalk | Ignibus | Royal Apollyon |
|:---:|:---:|:---:|
| ![Fire and sparks](blockbench/previews/khalk_fire.gif) | ![Wing movement](blockbench/previews/ignibus_fly.gif) | ![Royal attack](blockbench/previews/apollyon_royal_attack.gif) |

- **120 species and 11 variants.** All 131 catalog entries have 3D models and spawn eggs, including four Royal, four Void and three Nether variants.
- **One Kraken per save.** It can surface in different bodies of water. Everyone on a server shares the same dungeon. Retry as often as you like until the Heart falls. The Kraken stays dead for the rest of that save.
- **A rescue at sea.** Wild Healer can whisk you to safety if the Kraken catches you by surprise on your first encounter. Each player can receive this rescue once.
- **Equipment and food.** Summon a Spriggan, use the elemental staff for eight seconds of Strength and Fire Resistance, or try the soul incubator. There are 40 foods and 64 cooking recipes.
- **Dungeons and discoveries.** While exploring, 3–5 floor towers can appear in the Overworld, Nether and End. Their look and enemies follow the dimension and broad biome family. An attached side wing can extend an Ancient City while leaving its original halls intact.
- **Random structures and ores.** A hunter's shelter with a loot chest can appear on an open plot in a village. Three new ores generate in the Overworld, Nether and End. Each ore can be disabled in `config/lycanites-reborn/ores.json`.
- **Exploration rewards.** Dungeons have themed floor chests and separate boss loot tables with unique items.

## Creatures in the wild

| Location | What to watch for |
|---|---|
| Nether forests | Nether Spriggan pins its target with roots and heals in the heat. |
| Lava lakes | Magma Silex and Cephignis swim through lava. Watch the surface as you approach the shore. |
| End cities | Void Aegis guards the city. Check the sky before crossing between towers. |
| On land | Chupacabra heals for half the damage it deals. Maug and Dawon leap at their prey and inflict Slowness. |

Flames flicker around Khalk, Ignibus folds its wings and Ika switches animations as it crawls ashore. Cinder fires small fireballs.

<details>
<summary><strong>Full bestiary · 120 species across 17 families and 11 variants</strong></summary>

These creatures have spawn eggs. Natural spawning is still a work in progress. The Kraken and its Heart belong to a separate encounter.

| Family or variant | Creatures |
|---|---|
| Elementals (21) | Aegis, Argus, Banshee, Cinder, Eechetik, Geonach, Grue, Jengu, Nymph, Raidra, Reiver, Spectre, Spriggan, Sylph, Tremor, Vapula, Volcan, Wisp, Wraith, Xaphan, Zephyr |
| Beasts (16) | Balayang, Barghest, Bobeko, Brucha, Chupacabra, Conba, Dawon, Epion, Feradon, Jabberwock, Kobold, Maka, Maka Alpha, Maug, Warg, Wraamon |
| Insects (11) | Calpod, Concapede, Darkling, Erepede, Eyewig, Gorgomite, Jouste, Jouste Alpha, Ostimien, Vespid, Vespid Queen |
| Aquatics (10) | Abaia, Abtu, Cephignis, Herma, Ioray, Lacedon, Roa, Silex, Skylus, Stryder |
| Aberrations (9) | Asmodeus, Astaroth, Grell, Grigori, Krake, Naxiris, Shade, Trite, Yale |
| Undead (7) | Amalgalich, Cryptkeeper, Geist, Ghoul, Necrovore, Reaper, Wendigo |
| Demons (7) | Apollyon, Behemophet, Belphegor, Kathoga, Malwrath, Rahovart, Vorach |
| Dragons (6) | Cockatrice, Ignibus, Morock, Quetzodracl, Remobra, Zoataur |
| Imps (5) | Afrit, Arix, Clink, Gnekk, Pixen |
| Reptiles (5) | Arisaur, Aspid, Geken, Khalk, Thresher |
| Plants (5) | Ent, Shambler, Tpumpkyn, Treant, Triffid |
| Worms (4) | Crusk, Ika, Serpix, Umibas |
| Avians (4) | Raiko, Roc, Uvaraptor, Ventoraptor |
| Amphibians (3) | Aglebemu, Ningen, Salamander |
| Anthronians (3) | Ettin, Troll, Wildkin |
| Arachnids (3) | Frostweaver, Lycosa, Sutiramu |
| Golems (1) | Cherufe |
| Royal (4) | Royal Apollyon, Royal Grue, Royal Silex, Royal Spriggan |
| Nether (3) | Lava Jengu, Magma Silex, Nether Spriggan |
| Void (4) | Void Aegis, Void Darkling, Void Morock, Void Vapula |

</details>

Try `/summon lycanitesreborn:khalk ~ ~ ~` in Creative. For a Battle Burrito, combine cooked Kathoga, Maka, Arisaur, Bobeko and Aspid meat in any order.

## Into the Kraken

![A tiny ship approaching the Kraken, rendered for scale](blockbench/previews/kraken.png)

*The ship is shown for scale. The Kraken spans roughly 345 blocks in this pose.*

Swim into the turquoise spiral beneath the beak at the waterline to enter a separate dimension. Bring food and a Water Breathing potion. Wait for your party before entering the final chamber.

| In-game portal | Heart chamber |
|:---:|:---:|
| ![Entering the Kraken](docs/images/kraken-mouth.png) | ![Chest at the end of the dungeon](docs/images/kraken-arena.png) |

<details>
<summary><strong>Spoilers · routes, boss and advancements</strong></summary>

Look behind you at the entrance. The sea lantern returns you to the surface. Dive through the central channel or follow the air-filled passages on either side. Opening the chest in the final chamber awakens the Heart.

The Kraken reacts to hits. Only killing its 320 HP Heart ends the encounter. When you see the pulse warning, move more than eight blocks away.

| Advancement | How to earn it |
|---|---|
| Holy Diver | Enter the Kraken or visit an underwater dungeon. |
| To Die For... | Survive until the Heart falls. |
| One Step Closer | Awarded immediately after To Die For... |
| Unholy Confessions | Die inside or leave before victory. |

</details>

## Installation

1. Install **Java 21** and [Fabric Loader](https://fabricmc.net/use/installer/) **0.16.10 or later** for Minecraft **1.21.1**.
2. Download [Fabric API for 1.21.1](https://modrinth.com/mod/fabric-api/versions?g=1.21.1) and the `lycanites-reborn-fabric-….jar` from [Releases](https://github.com/p7x-dev/lycanites-reborn/releases). Alpha builds appear under **Pre-release**.
3. Place both JARs in `mods` and launch Fabric. For multiplayer, install matching versions on the server and each client.

**Alpha status.** Back up your world before updating. Some creatures are currently available only through spawn eggs in the Lycanites Reborn creative tab. Dungeon generation is experimental: biome variants are currently grouped, and a distinct dungeon for every biome plus a mini-boss on every floor are still unfinished. Taming, mounts, the bestiary and full classic dungeon generation also remain in development.

The early Lycanitary shader preview is bundled with the mod and copied to `shaderpacks` on the first client launch when Iris is installed. Select Lycanitary in shader settings to use it. The mod also works without Iris.

## Credits and source

Original mod and creatures by **Lycanite** and the original project contributors. Reborn is an independent project. The gallery shows model renders and animation previews. In-game lighting varies with client settings.

[License](LICENSE) · [Build guide](fabric-loader/README.md) · [Roadmap](ROADMAP.md)
