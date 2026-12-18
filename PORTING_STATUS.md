# Porting status

Target platform is Minecraft 1.21.1, Fabric Loader 0.16.10, Fabric API, and Java 21.

| Component | Status | Notes |
|---|---|---|
| Fabric build and metadata | Partial | Loom build succeeds. Metadata uses the Lycanites Reborn display name and retains existing `lycanitesreborn` IDs. |
| Creative inventory | Partial | Lists all registered items in the namespace except the tab icon. Includes 131 spawn eggs and 40 original foods. |
| Entities | Prototype | 120 base species, four Royal variants, four Void variants and three Nether variants have egg registrations. Catalog mobs use generic motion and retaliation goals. Spriggan and Grue have melee and revenge goals. Silex has aquatic movement. Natural spawning and original special abilities remain pending. |
| Entity models | Blockbench migration complete | All 131 entries use Blockbench geometry. 128 use the custom renderer. Maka, Maka Alpha and Roc use the legacy renderer with Blockbench meshes. In-game verification pending. |
| Original assets | Included locally | Source assets are packaged. Their runtime compatibility and usage have not all been checked. |
| Taming, pets, mounts | Not ported | Original systems remain Forge-based. |
| Summoning and soul progression | Prototype | A staff currently creates a Spriggan. Original contracts, resource costs, and progression are not ported. |
| Incubator | Prototype | The block creates a Spriggan when used with its spawn egg. Original incubation mechanics are not ported. |
| Staffs | Prototype | Summoning and elemental staffs are registered with recipes and simple effects. |
| Recipes | Partial | Staffs, incubator and 64 food recipes. Original food stats and vanilla effects are supported. Custom effects and drops requiring unported items remain pending. |
| Fluid world generation | Partial | Acid, ooze, poison, and moglava blocks are registered and their lake features are assigned to the original biome tags. Spring features are excluded until custom fluid registry entries are ported. The blocks currently use vanilla water/lava fluid behavior and textures. |
| Chunk spawning | Not ported | The original custom Forge feature is excluded from the Fabric build. |
| Dungeons and structures | Partial | The original dungeon system is pending. The Kraken has a dedicated interior dimension, two dry passages, a submerged shortcut and a Heart encounter. |
| Bestiary and discovery | Not ported | Original progression and interfaces remain unported. |
| Global events | Not ported | Original Forge event hooks remain unported. |
| New encounters | Alpha | Kraken and Heart use separate models outside the 131-entry catalog. In-game verification pending. |
| en_us and ru_ru | Partial | Existing source translations are preserved and new slice labels are merged in. Full coverage of new content is pending. |
| Client runtime verification | Pending | A user-provided client log showed the worldgen spring features require custom fluid registry entries that the prototype does not provide. Spring features are now excluded while lake features remain enabled. Retry world creation with a fresh build before considering worldgen verified. |
| Dedicated server verification | Pending | Fabric server loaded the mod entrypoint, then stopped because the local test environment had no accepted `eula.txt`. No EULA acceptance was made on the user's behalf. |
| Distribution rights | Review required | The source license restricts complete standalone redistribution without author permission. Current builds are local development artifacts. |
