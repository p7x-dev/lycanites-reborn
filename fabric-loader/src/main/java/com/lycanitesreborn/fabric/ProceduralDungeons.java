package com.lycanitesreborn.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registries;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.structure.StructurePiecesCollector;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureTerrainAdaptation;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.HeightLimitView;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.structure.StructureTemplateManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;

/** Vanilla structure-set dungeon generator. Every start is a spaced structure, not a feature tick. */
final class ProceduralDungeons extends Structure {
    static final MapCodec<ProceduralDungeons> CODEC = Structure.createCodec(ProceduralDungeons::new);
    private static StructureType<ProceduralDungeons> TYPE;
    private static StructurePieceType PIECE_TYPE;

    private ProceduralDungeons(Config config) { super(config); }

    static void register() {
        TYPE = Registry.register(Registries.STRUCTURE_TYPE, id("procedural_dungeon"), () -> CODEC);
        PIECE_TYPE = Registry.register(Registries.STRUCTURE_PIECE, id("procedural_dungeon"),
            (StructurePieceType.Simple) DungeonPiece::new);

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof PathAwareEntity boss) || !boss.getCommandTags().contains("lc.random.boss")) return;
            if (!(boss.getWorld() instanceof net.minecraft.server.world.ServerWorld world)) return;
            String table = world.getRegistryKey() == World.END ? "bosses/procedural_end"
                : world.getRegistryKey() == World.NETHER ? "bosses/procedural_nether" : "bosses/procedural_overworld";
            DungeonLoot.drop(world, boss, source, table);
        });
    }

    private static Identifier id(String path) { return Identifier.of(LycanitesFabric.MOD_ID, path); }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getStartX() + 8;
        int z = chunk.getStartZ() + 8;
        int surfaceY = context.chunkGenerator().getHeightInGround(x, z, Heightmap.Type.WORLD_SURFACE_WG,
            context.world(), context.noiseConfig());
        String biome = context.biomeSource().getBiome(x >> 2, surfaceY >> 2, z >> 2,
            context.noiseConfig().getMultiNoiseSampler()).getKey()
            .map(key -> key.getValue().getPath()).orElse("plains");
        float roll = context.random().nextFloat();
        boolean jungle = biome.contains("jungle");
        boolean ocean = biome.contains("ocean");
        boolean nether = switch (biome) {
            case "nether_wastes", "soul_sand_valley", "crimson_forest", "warped_forest", "basalt_deltas" -> true;
            default -> false;
        };
        boolean end = biome.equals("the_end") || biome.startsWith("end_");
        int y = ocean
            ? context.chunkGenerator().getHeightInGround(x, z, Heightmap.Type.OCEAN_FLOOR_WG,
                context.world(), context.noiseConfig())
            : surfaceY;
        int style;
        if (ocean) style = roll < .5f ? 4 : 5; // Seabed dungeon or glowing observatory with dungeon access.
        else if (nether) style = 7; // Basalt reliquary.
        else if (end) style = 8; // Void observatory.
        else if (jungle && roll < 0.35f) style = 2; // Jungle house with a buried dungeon.
        else {
            float adjusted = jungle ? (roll - 0.35f) / 0.65f : roll;
            style = adjusted < .14f ? 9 : adjusted < .36f ? 6
                : adjusted < .64f ? 1 : adjusted < .80f ? 3 : 0;
            // Lore outpost, catacomb, tower, shrine, or classic multi-room dungeon.
        }

        // Avoid steep slopes, liquid starts, and sites that would bury the entrance.
        int base = y;
        Heightmap.Type surfaceType = ocean ? Heightmap.Type.OCEAN_FLOOR_WG : Heightmap.Type.WORLD_SURFACE_WG;
        for (int dx : new int[]{-8, 0, 8}) for (int dz : new int[]{-8, 0, 8}) {
            int sampleY = context.chunkGenerator().getHeightInGround(x + dx, z + dz,
                surfaceType, context.world(), context.noiseConfig());
            int allowedSlope = nether || end ? 24 : (style == 1 || style == 2) ? 6 : 12;
            if (Math.abs(sampleY - base) > allowedSlope) return Optional.empty();
        }
        int floors = style == 3 ? 1 : 3 + context.random().nextInt(3);
        long seed = context.random().nextLong();
        BlockPos origin = new BlockPos(x, y, z);
        int depth = floors * 7 + 7;
        BlockBox bounds = style == 1
            ? new BlockBox(x - 10, y - 2, z - 15, x + 10, y + floors * 7 + 3, z + 10)
            : style == 2
                ? new BlockBox(x - 40, y - depth, z - 40, x + 40, y + 9, z + 40)
            : style == 3
                    ? new BlockBox(x - 8, y - 2, z - 8, x + 8, y + 8, z + 8)
                    : new BlockBox(x - 40, y - depth, z - 40, x + 40, y + 6, z + 40);
        return Optional.of(new StructurePosition(origin,
            collector -> collector.addPiece(new DungeonPiece(bounds, origin, floors, seed, biome, style))));
    }

    @Override public StructureType<?> getType() { return TYPE; }

    private record Room(int x, int z) {}
    private record Palette(Block wall, Block floor, Block trim, String[] mobs, String boss) {}

    private static final class DungeonPiece extends StructurePiece {
        private final BlockPos origin;
        private final int floors;
        private final long seed;
        private final String biome;
        private final int style;

        DungeonPiece(BlockBox bounds, BlockPos origin, int floors, long seed, String biome, int style) {
            super(PIECE_TYPE, 0, bounds);
            this.origin = origin.toImmutable();
            this.floors = floors;
            this.seed = seed;
            this.biome = biome;
            this.style = style;
        }

        DungeonPiece(NbtCompound nbt) {
            super(PIECE_TYPE, nbt);
            int[] p = nbt.getIntArray("Origin");
            this.origin = new BlockPos(p[0], p[1], p[2]);
            this.floors = nbt.getInt("Floors");
            this.seed = nbt.getLong("DungeonSeed");
            this.biome = nbt.getString("Biome");
            this.style = nbt.contains("Style") ? nbt.getInt("Style") : (nbt.getBoolean("Tower") ? 1 : 0);
        }

        @Override protected void writeNbt(StructureContext context, NbtCompound nbt) {
            nbt.putIntArray("Origin", new int[]{origin.getX(), origin.getY(), origin.getZ()});
            nbt.putInt("Floors", floors);
            nbt.putLong("DungeonSeed", seed);
            nbt.putString("Biome", biome);
            nbt.putInt("Style", style);
        }

        @Override public void generate(StructureWorldAccess world, net.minecraft.world.gen.StructureAccessor structureAccessor,
                                      ChunkGenerator chunkGenerator, Random ignored, BlockBox chunkBox,
                                      ChunkPos chunkPos, BlockPos pivot) {
            // Read only the current chunk's reference map; probing neighboring chunks here can
            // request unavailable chunks while the worldgen region is still being assembled.
            boolean overlapsVanillaStructure = world.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.STRUCTURE_REFERENCES)
                .getStructureReferences().keySet().stream()
                .anyMatch(structure -> !(structure instanceof ProceduralDungeons));
            if (overlapsVanillaStructure) return;
            Random random = Random.create(seed);
            Palette palette = palette(world.toServerWorld().getRegistryKey(), biome);
            if (style == 3) {
                buildShrine(world, chunkBox, palette, random);
                return;
            }
            boolean tower = style == 1;
            boolean house = style == 2;
            List<Set<Room>> layouts = new ArrayList<>();
            for (int level = 0; level < floors; level++)
                layouts.add(tower ? Set.of(new Room(0, 0)) : makeLayout(random));
            if (style == 4) buildUnderwaterEntrance(world, chunkBox, palette);
            else if (style == 5) buildAbyssalObservatory(world, chunkBox, palette);
            else if (style == 6) buildCatacombEntrance(world, chunkBox, palette);
            else if (style == 7) buildNetherReliquary(world, chunkBox, palette);
            else if (style == 8) buildEndObservatory(world, chunkBox, palette);
            else if (style == 9) buildLoreOutpost(world, chunkBox, palette, random);
            else if (tower) buildTowerEntrance(world, chunkBox, palette);
            else if (house) buildJungleHouse(world, chunkBox, palette);
            else buildEntrance(world, chunkBox, palette);
            for (int level = 0; level < floors; level++) {
                int y = tower ? level * 7 : -(level + 1) * 7;
                Set<Room> rooms = layouts.get(level);
                for (Room room : rooms) buildRoom(world, chunkBox, palette, room, y, rooms, level, tower);
                if (!tower) connectRooms(world, chunkBox, palette, rooms, y);
                placeRoomContent(world, chunkBox, palette, rooms, y, level, random, tower, style == 4 || style == 5);
            }
            if (tower) {
                addTowerDetails(world, chunkBox, palette);
                addTowerStairwell(world, chunkBox, palette);
            } else addAccessShaft(world, chunkBox, palette);
        }

        private Set<Room> makeLayout(Random random) {
            Set<Room> rooms = new HashSet<>();
            rooms.add(new Room(0, 0));
            int target = 4 + random.nextInt(4);
            while (rooms.size() < target) {
                List<Room> frontier = new ArrayList<>();
                for (Room room : rooms) for (int[] d : new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
                    Room next = new Room(room.x + d[0], room.z + d[1]);
                    if (Math.abs(next.x) <= 2 && Math.abs(next.z) <= 2 && !rooms.contains(next)) frontier.add(next);
                }
                if (frontier.isEmpty()) break;
                rooms.add(frontier.get(random.nextInt(frontier.size())));
            }
            return rooms;
        }

        private void buildEntrance(StructureWorldAccess world, BlockBox box, Palette p) {
            // A compact, weathered forecourt frames the descending dungeon entrance.
            for (int x = -7; x <= 7; x++) for (int z = -5; z <= 7; z++) {
                if (Math.abs(x) <= 5 || Math.abs(z) <= 5) {
                    Block block = Math.floorMod(x * 13 + z * 7, 9) == 0 ? p.trim : p.floor;
                    set(world, box, origin.add(x, 0, z), block.getDefaultState());
                }
            }
            // Broken low walls leave the approach open and keep the silhouette irregular.
            for (int x = -7; x <= 7; x++) for (int h = 1; h <= 3; h++)
                if (Math.abs(x) > 1 || h == 3) set(world, box, origin.add(x, h, 7), p.wall.getDefaultState());
            for (int side : new int[]{-7, 7}) for (int z = -4; z <= 6; z++) {
                int height = 2 + Math.floorMod(z * 3 + side, 3);
                for (int h = 1; h <= height; h++) if (Math.floorMod(z + h * 2, 7) != 0)
                    set(world, box, origin.add(side, h, z), h == height ? p.trim.getDefaultState() : p.wall.getDefaultState());
            }
            // Tall gate pillars and a lintel form a readable landmark from a distance.
            for (int side : new int[]{-3, 3}) {
                for (int h = 1; h <= 5; h++) set(world, box, origin.add(side, h, -5), p.wall.getDefaultState());
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                    set(world, box, origin.add(side + dx, 5, -5 + dz), p.trim.getDefaultState());
                set(world, box, origin.add(side, 6, -5), p.trim.getDefaultState());
                set(world, box, origin.add(side, 4, -5), Blocks.LANTERN.getDefaultState());
            }
            for (int x = -3; x <= 3; x++) {
                set(world, box, origin.add(x, 5, -5), p.trim.getDefaultState());
                set(world, box, origin.add(x, 6, -5), p.wall.getDefaultState());
            }
            for (int x = -1; x <= 1; x++) for (int h = 1; h <= 4; h++)
                set(world, box, origin.add(x, h, -5), Blocks.AIR.getDefaultState());
            // Broad steps descend from the gate toward the central shaft.
            for (int step = 1; step <= 6; step++) {
                int y = -Math.min(3, (step + 1) / 2);
                for (int lane = -2; lane <= 2; lane++) {
                    set(world, box, origin.add(lane, y, -5 + step), p.floor.getDefaultState());
                    for (int clear = 1; clear <= 3; clear++)
                        set(world, box, origin.add(lane, y + clear, -5 + step), Blocks.AIR.getDefaultState());
                }
            }
            // Fallen stones and moss break up the outline of the forecourt.
            for (BlockPos rubble : new BlockPos[]{origin.add(-8, 0, -3), origin.add(8, 0, 1), origin.add(-6, 0, 8), origin.add(6, 0, 8)})
                set(world, box, rubble, p.trim.getDefaultState());
            for (BlockPos moss : new BlockPos[]{origin.add(-7, 1, 0), origin.add(7, 1, 4), origin.add(-5, 1, 7), origin.add(5, 1, 7)})
                set(world, box, moss, Blocks.MOSS_BLOCK.getDefaultState());
        }

        private void buildTowerEntrance(StructureWorldAccess world, BlockBox box, Palette p) {
            // A straight, broad approach makes the tower entrance visible in the landscape.
            for (int z = -15; z <= -7; z++) for (int x = -3; x <= 3; x++) {
                Block block = Math.floorMod(x * 5 + z, 11) == 0 ? p.trim : p.floor;
                set(world, box, origin.add(x, 0, z), block.getDefaultState());
            }
            for (int side : new int[]{-4, 4}) {
                for (int h = 1; h <= 5; h++) set(world, box, origin.add(side, h, -8), p.wall.getDefaultState());
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                    set(world, box, origin.add(side + dx, 5, -8 + dz), p.trim.getDefaultState());
                set(world, box, origin.add(side, 4, -8), Blocks.LANTERN.getDefaultState());
            }
            for (int x = -4; x <= 4; x++) {
                set(world, box, origin.add(x, 5, -8), p.trim.getDefaultState());
                set(world, box, origin.add(x, 6, -8), p.wall.getDefaultState());
            }
            for (int x = -1; x <= 1; x++) for (int h = 1; h <= 5; h++)
                set(world, box, origin.add(x, h, -8), Blocks.AIR.getDefaultState());
            for (int side : new int[]{-6, 6}) {
                for (int h = 0; h <= 2 + Math.floorMod(side, 3); h++)
                    set(world, box, origin.add(side, h, -7), h == 0 ? p.floor.getDefaultState() : p.trim.getDefaultState());
                set(world, box, origin.add(side, 1, -6), Blocks.MOSS_BLOCK.getDefaultState());
            }
            for (BlockPos rubble : new BlockPos[]{origin.add(-5, 0, -12), origin.add(5, 0, -10), origin.add(-4, 0, -6), origin.add(4, 0, -6)})
                set(world, box, rubble, p.trim.getDefaultState());
        }

        private void buildUnderwaterEntrance(StructureWorldAccess world, BlockBox box, Palette p) {
            // A broad seabed platform and broken arcade make the submerged dungeon
            // recognizable from above, with an open central stairwell into the first floor.
            for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
                boolean rim = Math.abs(x) >= 7 || Math.abs(z) >= 7;
                Block floor = rim && Math.floorMod(x * 3 + z * 5, 5) == 0 ? p.trim : p.floor;
                set(world, box, origin.add(x, 0, z), floor.getDefaultState());
            }
            for (int side : new int[]{-7, 7}) for (int z = -6; z <= 6; z++) {
                int height = 2 + Math.floorMod(z * 3 + side, 3);
                for (int h = 1; h <= height; h++) {
                    if (Math.abs(z) <= 1 && h <= 3) continue;
                    set(world, box, origin.add(side, h, z), h == height ? p.trim.getDefaultState() : p.wall.getDefaultState());
                }
            }
            for (int z : new int[]{-7, 7}) for (int x = -7; x <= 7; x++) {
                if (Math.abs(x) <= 1 && z == -7) continue;
                if (Math.floorMod(x + z, 4) != 0)
                    set(world, box, origin.add(x, 1 + Math.floorMod(x * x + z, 3), z), p.wall.getDefaultState());
            }
            for (int x : new int[]{-3, 3}) {
                for (int h = 1; h <= 5; h++) set(world, box, origin.add(x, h, -7), p.wall.getDefaultState());
                set(world, box, origin.add(x, 4, -7), Blocks.SEA_LANTERN.getDefaultState());
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                    set(world, box, origin.add(x + dx, 5, -7 + dz), p.trim.getDefaultState());
            }
            for (int x = -2; x <= 2; x++) for (int z = -12; z <= -8; z++)
                set(world, box, origin.add(x, 0, z), (z == -10 && Math.abs(x) == 2
                    ? p.trim : p.floor).getDefaultState());
            for (BlockPos rubble : new BlockPos[]{origin.add(-9, 0, -4), origin.add(9, 0, 3),
                    origin.add(-6, 0, 9), origin.add(6, 0, -9)})
                set(world, box, rubble, p.trim.getDefaultState());
        }

        private void buildAbyssalObservatory(StructureWorldAccess world, BlockBox box, Palette p) {
            // A luminous circular ruin marks a second, rarer entrance into the seabed floors.
            for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
                int radius = x * x + z * z;
                if (radius <= 144 && radius >= 81) {
                    Block block = radius > 125 || Math.floorMod(x + z, 7) == 0 ? p.trim : p.floor;
                    set(world, box, origin.add(x, 0, z), block.getDefaultState());
                }
            }
            for (int y = 1; y <= 9; y++) {
                // Offset the beacon from the central stairwell so both remain intact.
                set(world, box, origin.add(0, y, 5), (y == 9 ? Blocks.SEA_LANTERN : p.wall).getDefaultState());
                if (y <= 5 && y % 2 == 1) for (int arm : new int[]{-1, 1}) {
                    set(world, box, origin.add(arm * 2, y, 5), p.trim.getDefaultState());
                    set(world, box, origin.add(0, y, 5 + arm * 2), p.trim.getDefaultState());
                }
            }
            for (int[] side : new int[][]{{-9,0},{9,0},{0,-9},{0,9}}) {
                for (int y = 1; y <= 5; y++) set(world, box, origin.add(side[0], y, side[1]), p.wall.getDefaultState());
                set(world, box, origin.add(side[0], 6, side[1]), Blocks.SEA_LANTERN.getDefaultState());
                set(world, box, origin.add(side[0] * 2 / 3, 1, side[1] * 2 / 3), Blocks.CYAN_STAINED_GLASS.getDefaultState());
            }
            for (int x = -2; x <= 2; x++) for (int z = 3; z <= 7; z++)
                if (Math.abs(x) == 2 || Math.abs(z - 5) == 2)
                    set(world, box, origin.add(x, 0, z), p.floor.getDefaultState());
        }

        private void buildCatacombEntrance(StructureWorldAccess world, BlockBox box, Palette p) {
            // A sunken grave court and broken lintel lead directly to the central stairs.
            for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
                if (Math.abs(x) <= 6 || Math.abs(z) <= 6)
                    set(world, box, origin.add(x, 0, z), Math.floorMod(x * 3 + z, 9) == 0
                        ? p.trim.getDefaultState() : p.floor.getDefaultState());
            }
            for (int side : new int[]{-6, 6}) {
                for (int y = 1; y <= 3; y++) {
                    set(world, box, origin.add(side, y, -6), p.wall.getDefaultState());
                    set(world, box, origin.add(side, y, 6), p.wall.getDefaultState());
                }
                set(world, box, origin.add(side, 4, -6), p.trim.getDefaultState());
                set(world, box, origin.add(side, 4, 6), p.trim.getDefaultState());
            }
            for (int side : new int[]{-5, 5}) {
                for (int y = 1; y <= 5; y++) set(world, box, origin.add(side, y, -7), p.wall.getDefaultState());
                set(world, box, origin.add(side, 5, -7), p.trim.getDefaultState());
                set(world, box, origin.add(side, 4, -7), Blocks.LANTERN.getDefaultState());
            }
            for (int x = -5; x <= 5; x++) set(world, box, origin.add(x, 5, -7), p.trim.getDefaultState());
            for (int step = 1; step <= 5; step++) for (int x = -2; x <= 2; x++) {
                int y = -((step + 1) / 2);
                set(world, box, origin.add(x, y, -7 + step), p.floor.getDefaultState());
                for (int clear = 1; clear <= 3; clear++)
                    set(world, box, origin.add(x, y + clear, -7 + step), Blocks.AIR.getDefaultState());
            }
            for (int[] grave : new int[][]{{-4,-4},{4,-4},{-4,4},{4,4}}) {
                set(world, box, origin.add(grave[0], 1, grave[1]), p.trim.getDefaultState());
                set(world, box, origin.add(grave[0], 2, grave[1]), Blocks.SOUL_LANTERN.getDefaultState());
            }
        }

        private void buildNetherReliquary(StructureWorldAccess world, BlockBox box, Palette p) {
            // Basalt pillars and a cross-shaped causeway give the Nether dungeon a strong silhouette.
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
                if (Math.abs(x) <= 2 || Math.abs(z) <= 2)
                    set(world, box, origin.add(x, 0, z), Math.floorMod(x + z, 8) == 0
                        ? Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState() : p.floor.getDefaultState());
            }
            for (int sx : new int[]{-8, 8}) for (int sz : new int[]{-8, 8}) {
                int height = 7 + Math.floorMod(sx - sz, 4);
                for (int y = 1; y <= height; y++)
                    set(world, box, origin.add(sx, y, sz), y % 3 == 0 ? p.trim.getDefaultState() : p.wall.getDefaultState());
                set(world, box, origin.add(sx, height + 1, sz), Blocks.SOUL_LANTERN.getDefaultState());
            }
            for (int side : new int[]{-3, 3}) {
                for (int y = 1; y <= 6; y++) set(world, box, origin.add(side, y, -8), p.wall.getDefaultState());
                for (int x = -3; x <= 3; x++) set(world, box, origin.add(x, 7, -8), p.trim.getDefaultState());
                set(world, box, origin.add(side, 5, -8), Blocks.GLOWSTONE.getDefaultState());
            }
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
                set(world, box, origin.add(x, 0, z), p.trim.getDefaultState());
        }

        private void buildEndObservatory(StructureWorldAccess world, BlockBox box, Palette p) {
            // An endstone ring, purpur ribs, and end-rod beacons frame the descent into the island.
            for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
                int radius = x * x + z * z;
                if (radius >= 49 && radius <= 81)
                    set(world, box, origin.add(x, 0, z), Math.floorMod(x - z, 6) == 0
                        ? p.trim.getDefaultState() : p.floor.getDefaultState());
            }
            for (int[] rib : new int[][]{{-6,-6},{-6,6},{6,-6},{6,6}}) {
                for (int y = 1; y <= 9; y++) {
                    set(world, box, origin.add(rib[0], y, rib[1]), y % 3 == 0 ? p.trim.getDefaultState() : p.wall.getDefaultState());
                    if (y % 3 == 0) set(world, box, origin.add(rib[0], y + 1, rib[1]), Blocks.END_ROD.getDefaultState());
                }
            }
            for (int y = 1; y <= 7; y++) set(world, box, origin.add(0, y, 0), y == 7
                ? Blocks.END_ROD.getDefaultState() : p.wall.getDefaultState());
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
                if (Math.abs(x) == 2 || Math.abs(z) == 2)
                    set(world, box, origin.add(x, 0, z), p.trim.getDefaultState());
        }

        private void buildLoreOutpost(StructureWorldAccess world, BlockBox box, Palette p, Random random) {
            // A ruined field archive tells a small story through a survey table, abandoned camp,
            // broken watch posts, and a stair into the buried rooms below.
            for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
                if (Math.abs(x) <= 6 || Math.abs(z) <= 6) {
                    boolean path = z >= -8 && z <= -3 && Math.abs(x) <= 1;
                    Block floor = path ? p.trim : (Math.floorMod(x * 5 + z * 3, 11) == 0 ? p.trim : p.floor);
                    set(world, box, origin.add(x, 0, z), floor.getDefaultState());
                }
            }
            for (int[] post : new int[][]{{-6,-6},{-6,6},{6,-6},{6,6}}) {
                int height = 2 + random.nextInt(4);
                for (int y = 1; y <= height; y++) {
                    if (Math.floorMod(post[0] + post[1] + y, 5) != 0)
                        set(world, box, origin.add(post[0], y, post[1]), y == height ? p.trim.getDefaultState() : p.wall.getDefaultState());
                }
            }
            for (int side : new int[]{-5, 5}) for (int z = -4; z <= 4; z++) {
                if (Math.floorMod(z + side, 4) != 0)
                    set(world, box, origin.add(side, 1 + Math.floorMod(z * z, 3), z), p.wall.getDefaultState());
            }
            set(world, box, origin.add(-2, 1, 0), Blocks.BOOKSHELF.getDefaultState());
            set(world, box, origin.add(-1, 1, 0), Blocks.LECTERN.getDefaultState());
            set(world, box, origin.add(-2, 2, 0), Blocks.COBWEB.getDefaultState());
            set(world, box, origin.add(2, 1, 1), Blocks.BARREL.getDefaultState());
            set(world, box, origin.add(3, 1, 2), Blocks.CHEST.getDefaultState());
            if (box.contains(origin.add(3, 1, 2)))
                attachLoot(world, origin.add(3, 1, 2), "chests/procedural/overworld/floor_1", random.nextLong());
            set(world, box, origin.add(3, 1, -2), Blocks.CAMPFIRE.getDefaultState()
                .with(net.minecraft.block.CampfireBlock.LIT, false));
            for (int side : new int[]{-2, 2}) {
                for (int y = 1; y <= 4; y++) set(world, box, origin.add(side, y, -6), p.wall.getDefaultState());
                set(world, box, origin.add(side, 3, -6), Blocks.LANTERN.getDefaultState());
            }
            for (int x = -2; x <= 2; x++) set(world, box, origin.add(x, 5, -6), p.trim.getDefaultState());
            for (int x = -1; x <= 1; x++) for (int y = 1; y <= 4; y++)
                set(world, box, origin.add(x, y, -6), Blocks.AIR.getDefaultState());
            for (int step = 1; step <= 6; step++) {
                int y = -Math.min(3, (step + 1) / 2);
                for (int lane = -2; lane <= 2; lane++) {
                    set(world, box, origin.add(lane, y, -5 + step), p.floor.getDefaultState());
                    for (int clear = 1; clear <= 3; clear++)
                        set(world, box, origin.add(lane, y + clear, -5 + step), Blocks.AIR.getDefaultState());
                }
            }
            set(world, box, origin.add(-5, 1, 5), Blocks.SOUL_LANTERN.getDefaultState());
            set(world, box, origin.add(5, 1, -5), Blocks.SOUL_LANTERN.getDefaultState());
        }

        private void buildJungleHouse(StructureWorldAccess world, BlockBox box, Palette p) {
            // A lived-in jungle hut hides a multi-level dungeon below its floor.
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
                set(world, box, origin.add(x, 0, z), Blocks.JUNGLE_PLANKS.getDefaultState());
            }
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
                boolean edge = Math.abs(x) == 5 || Math.abs(z) == 5;
                if (!edge) continue;
                for (int h = 1; h <= 4; h++) {
                    boolean doorway = z == -5 && Math.abs(x) <= 1 && h <= 3;
                    boolean window = h >= 2 && h <= 3 && ((Math.abs(x) == 5 && z == 0) || (Math.abs(z) == 5 && x == 3));
                    if (doorway) set(world, box, origin.add(x, h, z), Blocks.AIR.getDefaultState());
                    else if (window) set(world, box, origin.add(x, h, z), Blocks.GLASS_PANE.getDefaultState());
                    else set(world, box, origin.add(x, h, z), Blocks.JUNGLE_PLANKS.getDefaultState());
                }
            }
            for (int sx : new int[]{-5, 5}) for (int sz : new int[]{-5, 5})
                for (int h = 0; h <= 5; h++) set(world, box, origin.add(sx, h, sz), Blocks.JUNGLE_LOG.getDefaultState());
            // A stepped plank roof and raised ridge distinguish the hut from a vanilla jungle temple.
            for (int x = -5; x <= 5; x++) {
                int roofY = 5 + (5 - Math.abs(x)) / 2;
                for (int z = -5; z <= 5; z++)
                    set(world, box, origin.add(x, roofY, z), Blocks.JUNGLE_PLANKS.getDefaultState());
            }
            for (int z = -5; z <= 5; z++) set(world, box, origin.add(0, 8, z), Blocks.JUNGLE_LOG.getDefaultState());
            // A short plank walk leads to the open doorway.
            for (int z = -11; z <= -6; z++) for (int x = -1; x <= 1; x++)
                set(world, box, origin.add(x, 0, z), Math.floorMod(z + x, 4) == 0
                    ? Blocks.MOSSY_COBBLESTONE.getDefaultState() : Blocks.JUNGLE_PLANKS.getDefaultState());
            for (int h = 1; h <= 3; h++) set(world, box, origin.add(4, h, 4), Blocks.COBBLESTONE.getDefaultState());
            set(world, box, origin.add(4, 4, 4), Blocks.LANTERN.getDefaultState());
            for (BlockPos moss : new BlockPos[]{origin.add(-6, 1, -3), origin.add(6, 1, 2), origin.add(-4, 1, 6), origin.add(4, 1, 6)})
                set(world, box, moss, Blocks.MOSS_BLOCK.getDefaultState());
        }

        private void buildShrine(StructureWorldAccess world, BlockBox box, Palette p, Random random) {
            // Small, independent biome shrine with an altar, two wardens, and a loot cache.
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
                if (Math.abs(x) > 3 && Math.abs(z) > 3) continue;
                if (Math.floorMod(x * 7 + z * 5, 17) != 0)
                    set(world, box, origin.add(x, 0, z), Math.floorMod(x - z, 7) == 0
                        ? p.trim.getDefaultState() : p.floor.getDefaultState());
            }
            for (int sx : new int[]{-4, 4}) for (int sz : new int[]{-4, 4}) {
                int height = 3 + random.nextInt(3);
                for (int h = 1; h <= height; h++)
                    if (Math.floorMod(h + sx - sz, 5) != 0)
                        set(world, box, origin.add(sx, h, sz), h == height ? p.trim.getDefaultState() : p.wall.getDefaultState());
            }
            for (int x = -2; x <= 2; x++) {
                set(world, box, origin.add(x, 1, 0), p.trim.getDefaultState());
                set(world, box, origin.add(x, 2, 0), p.wall.getDefaultState());
            }
            set(world, box, origin.add(0, 3, 0), Blocks.SOUL_LANTERN.getDefaultState());
            BlockPos chest = origin.add(3, 1, 3);
            set(world, box, chest, Blocks.CHEST.getDefaultState());
            if (box.contains(chest)) attachLoot(world, chest,
                "chests/procedural/" + dimensionName(world) + "/floor_1", random.nextLong());
            spawn(world, box, origin.add(-2, 1, 2), choose(random, p.mobs, true), "lc.random.shrine.warden");
            spawn(world, box, origin.add(2, 1, -2), choose(random, p.mobs, false), "lc.random.shrine.guard");
            for (BlockPos moss : new BlockPos[]{origin.add(-5, 1, 0), origin.add(5, 1, 0), origin.add(0, 1, -5), origin.add(0, 1, 5)})
                set(world, box, moss, Blocks.MOSS_BLOCK.getDefaultState());
        }

        private void addTowerDetails(StructureWorldAccess world, BlockBox box, Palette p) {
            for (int sx : new int[]{-1, 1}) for (int sz : new int[]{-1, 1}) {
                for (int y = 0; y <= floors * 7 - 2; y++) {
                    Block block = Math.floorMod(y, 7) <= 1 ? p.trim : p.wall;
                    set(world, box, origin.add(sx * 7, y, sz * 7), block.getDefaultState());
                }
            }
            int parapetY = floors * 7 - 1;
            for (int i = -7; i <= 7; i++) {
                if (Math.floorMod(i, 2) == 0) {
                    for (int[] edge : new int[][]{{i, -7}, {i, 7}, {-7, i}, {7, i}})
                        set(world, box, origin.add(edge[0], parapetY, edge[1]), p.trim.getDefaultState());
                }
            }
            for (int sx : new int[]{-1, 1}) for (int sz : new int[]{-1, 1})
                set(world, box, origin.add(sx * 7, floors * 7, sz * 7), p.trim.getDefaultState());
        }

        private void addTowerStairwell(StructureWorldAccess world, BlockBox box, Palette p) {
            buildSpiralStairs(world, box, p, true);
        }

        private void buildRoom(StructureWorldAccess world, BlockBox box, Palette p, Room room, int level,
                               Set<Room> rooms, int floor, boolean tower) {
            int cx = room.x * 14, cz = room.z * 14, y = level;
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int h = 0; h <= 5; h++) {
                boolean edge = Math.abs(x) == 6 || Math.abs(z) == 6 || h == 5;
                boolean shaft = room.x == 0 && room.z == 0 && Math.abs(x) <= 1 && Math.abs(z) <= 1;
                Block block = edge ? p.wall : h == 0 && !shaft ? p.floor : Blocks.AIR;
                boolean exterior = (Math.abs(x) == 6 && !rooms.contains(new Room(room.x + Integer.signum(x), room.z)))
                    || (Math.abs(z) == 6 && !rooms.contains(new Room(room.x, room.z + Integer.signum(z))));
                if (!tower && exterior && h >= 2 && h <= 3 && (x == 0 || z == 0) && floor > 0) block = Blocks.AIR;
                if (tower && floor > 0 && h >= 2 && h <= 3
                        && ((Math.abs(x) == 6 && z == 0) || (Math.abs(z) == 6 && x == 0)))
                    block = Blocks.GLASS_PANE;
                if (room.x == 0 && room.z == 0 && floor == 0 && z == -6 && x >= -1 && x <= 1 && h >= 1 && h <= 3)
                    block = Blocks.AIR;
                if (block == p.wall && Math.floorMod(cx + x * 3 + cz + z * 5 + h + floor, 11) == 0)
                    block = p.trim;
                set(world, box, origin.add(cx + x, y + h, cz + z), block.getDefaultState());
            }
            for (int x : new int[]{-6,6}) for (int z : new int[]{-6,6})
                for (int h = 1; h <= 4; h++) set(world, box, origin.add(cx+x,y+h,cz+z), p.trim.getDefaultState());
            if (room.x == 0 && room.z == 0) for (int h = 0; h < 5; h++)
                set(world, box, origin.add(0, y+h, 0), Blocks.SCAFFOLDING.getDefaultState());
            if (floor == 0 && room.x == 0 && room.z == 0)
                for (int step = 1; step <= 4; step++) set(world, box, origin.add(0, 0, -6-step), p.floor.getDefaultState());
        }

        private void connectRooms(StructureWorldAccess world, BlockBox box, Palette p, Set<Room> rooms, int y) {
            for (Room room : rooms) for (int[] d : new int[][]{{1,0},{0,1}}) {
                if (!rooms.contains(new Room(room.x + d[0], room.z + d[1]))) continue;
                for (int lane = -1; lane <= 1; lane++) for (int step = 6; step <= 8; step++) for (int h = 1; h <= 3; h++) {
                    int x = room.x * 14 + (d[0] == 1 ? step : lane);
                    int z = room.z * 14 + (d[1] == 1 ? step : lane);
                    set(world, box, origin.add(x, y + h, z), Blocks.AIR.getDefaultState());
                }
            }
        }

        private void addAccessShaft(StructureWorldAccess world, BlockBox box, Palette p) {
            buildSpiralStairs(world, box, p, false);
        }

        private void buildSpiralStairs(StructureWorldAccess world, BlockBox box, Palette p, boolean upward) {
            int height = floors * 7;
            int baseY = upward ? 0 : (style == 0 || style == 9 || style == 6 ? -3 : 0);
            int firstPath = upward || (style != 0 && style != 6 && style != 9) ? 0 : style == 6 ? 0 : 4;
            for (int y = upward ? 0 : -height; y <= (upward ? height + 1 : 1); y++)
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                    set(world, box, origin.add(x, y, z), Blocks.AIR.getDefaultState());

            int[][] path = {{0,-1},{1,-1},{1,0},{1,1},{0,1},{-1,1},{-1,0},{-1,-1}};
            Block stairs = p.wall == Blocks.BLACKSTONE ? Blocks.BLACKSTONE_STAIRS
                : p.floor == Blocks.END_STONE_BRICKS ? Blocks.PURPUR_STAIRS
                : p.floor == Blocks.DARK_PRISMARINE ? Blocks.PRISMARINE_BRICK_STAIRS
                : p.floor == Blocks.MOSS_BLOCK ? Blocks.MOSSY_STONE_BRICK_STAIRS
                : Blocks.POLISHED_DEEPSLATE_STAIRS;
            int stepCount = upward ? height : height + baseY;
            for (int step = 0; step <= stepCount; step++) {
                int index = (firstPath + step) % path.length, next = (index + 1) % path.length;
                int dx = path[next][0] - path[index][0], dz = path[next][1] - path[index][1];
                Direction facing = dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST
                    : dz > 0 ? Direction.SOUTH : Direction.NORTH;
                BlockPos pos = origin.add(path[index][0], upward ? step : baseY - step, path[index][1]);
                set(world, box, pos, stairs.getDefaultState().with(StairsBlock.FACING, facing));
            }
        }

        private void placeRoomContent(StructureWorldAccess world, BlockBox box, Palette p, Set<Room> rooms,
                                      int y, int level, Random random, boolean tower, boolean underwater) {
            List<Room> list = new ArrayList<>(rooms);
            list.sort(java.util.Comparator.comparingInt(Room::x).thenComparingInt(Room::z));
            String floorTag = "lc.random.floor." + level;
            var serverWorld = world.toServerWorld();
            int population = DungeonConfig.mobsPerRoom(serverWorld, underwater);
            int lycanites = Math.min(population, DungeonConfig.lycanitesPerRoom(serverWorld, underwater));
            BlockPos[] boundSpawns = {
                origin.add(-4, y + 1, -4), origin.add(4, y + 1, -4),
                origin.add(-4, y + 1, 4), origin.add(4, y + 1, 4),
                origin.add(-3, y + 1, -1), origin.add(3, y + 1, -1),
                origin.add(-3, y + 1, 1), origin.add(3, y + 1, 1)
            };
            for (int i = 0; i < list.size(); i++) {
                Room room = list.get(i);
                int cx = room.x * 14, cz = room.z * 14;
                if (tower) {
                    cx = cz = 0;
                }
                if (tower || i != 0) {
                    BlockPos chest = origin.add(cx + 5, y + 1, cz + 5);
                    set(world, box, chest, Blocks.CHEST.getDefaultState());
                    if (box.contains(chest)) attachLoot(world, chest, chestLootTable(world, level, underwater), random.nextLong());
                }
                for (int mob = 0; mob < population; mob++) {
                    BlockPos center = origin.add(cx, y + 1, cz);
                    BlockPos spawnPos = DungeonConfig.bindToRoomSpawnPoints()
                        ? boundSpawns[mob % boundSpawns.length].add(cx, 0, cz)
                        : DungeonConfig.spawnPoint(random, center, mob);
                    spawn(world, box, spawnPos, choose(random, p.mobs, mob < lycanites), floorTag);
                }
            }
            if (level < floors - 1) {
                spawn(world, box, origin.add(0, y + 1, 5), choose(random, p.mobs, true), "lc.random.miniboss." + level);
            } else {
                spawn(world, box, origin.add(0, y + 1, 5), p.boss, "lc.random.boss");
            }
        }

        private static String chestLootTable(StructureWorldAccess world, int level, boolean underwater) {
            return underwater
                ? "chests/procedural/underwater/floor_" + (level + 1)
                : "chests/procedural/" + dimensionName(world) + "/floor_" + (level + 1);
        }

        private static void set(StructureWorldAccess world, BlockBox box, BlockPos pos, net.minecraft.block.BlockState state) {
            if (box.contains(pos)) world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
        }

        private static void attachLoot(StructureWorldAccess world, BlockPos pos, String table, long seed) {
            if (world.getBlockEntity(pos) instanceof net.minecraft.block.entity.ChestBlockEntity chest)
                chest.setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, id(table)), seed);
        }

        private static String dimensionName(StructureWorldAccess world) {
            var key = world.toServerWorld().getRegistryKey();
            return key == World.END ? "the_end" : key == World.NETHER ? "the_nether" : "overworld";
        }

        private static String choose(Random random, String[] mobs, boolean modded) {
            String[] matching = java.util.Arrays.stream(mobs)
                .filter(name -> name.startsWith(LycanitesFabric.MOD_ID + ":") == modded)
                .filter(DungeonPiece::fitsStandardRoom).toArray(String[]::new);
            if (matching.length == 0) return modded ? LycanitesFabric.MOD_ID + ":grue" : "minecraft:zombie";
            return matching[random.nextInt(matching.length)];
        }

        private static boolean fitsStandardRoom(String name) {
            Identifier mobId = name.indexOf(':') >= 0 ? Identifier.of(name) : id(name);
            EntityType<?> type = Registries.ENTITY_TYPE.getOrEmpty(mobId).orElse(null);
            if (type == null) return false;
            var dimensions = type.getDimensions();
            return dimensions.width() <= 2.2f && dimensions.height() <= 4.0f;
        }

        private static void spawn(StructureWorldAccess world, BlockBox box, BlockPos pos, String name, String tag) {
            if (!box.contains(pos)) return;
            Identifier mobId = name.indexOf(':') >= 0 ? Identifier.of(name) : id(name);
            EntityType<?> type = Registries.ENTITY_TYPE.getOrEmpty(mobId).orElse(EntityType.ZOMBIE);
            var dimensions = type.getDimensions();
            if (dimensions.width() > 2.2f || dimensions.height() > 4.0f) return;
            if (!(type.create(world.toServerWorld()) instanceof PathAwareEntity entity)) return;
            entity.refreshPositionAndAngles(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
            if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down()) || !world.isSpaceEmpty(entity)) return;
            entity.initialize(world, world.getLocalDifficulty(pos), SpawnReason.STRUCTURE, null);
            entity.setPersistent();
            entity.addCommandTag(tag);
            if (tag.startsWith("lc.random.miniboss.")) {
                var health = entity.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
                if (health != null) { double max = Math.max(30, health.getBaseValue() * 2.5); health.setBaseValue(max); entity.setHealth((float) max); }
                var damage = entity.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
                if (damage != null) damage.setBaseValue(Math.max(8, damage.getBaseValue() * 1.5));
                entity.setCustomName(Text.literal("Floor Warden"));
                entity.setCustomNameVisible(true);
            }
            world.spawnEntity(entity);
        }
    }

    private static Palette palette(RegistryKey<World> dimension, String biome) {
        if (dimension == World.END) return new Palette(Blocks.PURPUR_BLOCK, Blocks.END_STONE_BRICKS, Blocks.PURPUR_PILLAR,
            new String[]{"lycanitesreborn:void_aegis","lycanitesreborn:grue","minecraft:endermite","minecraft:silverfish"}, "apollyon");
        if (dimension == World.NETHER) return new Palette(Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS,
            new String[]{"lycanitesreborn:cinder","lycanitesreborn:nether_spriggan","minecraft:magma_cube","minecraft:zombified_piglin"}, "behemophet");
        if (biome.contains("desert") || biome.contains("badlands")) return new Palette(Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CHISELED_SANDSTONE,
            new String[]{"lycanitesreborn:aspid","lycanitesreborn:maug","lycanitesreborn:grue","minecraft:husk","minecraft:stray"}, "troll");
        if (biome.contains("snow") || biome.contains("frozen")) return new Palette(Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.ICE,
            new String[]{"lycanitesreborn:wraith","lycanitesreborn:grue","lycanitesreborn:aspid","minecraft:stray","minecraft:skeleton"}, "vorach");
        if (biome.contains("swamp") || biome.contains("mangrove")) return new Palette(Blocks.MOSSY_STONE_BRICKS, Blocks.MUD_BRICKS, Blocks.MOSS_BLOCK,
            new String[]{"lycanitesreborn:aspid","lycanitesreborn:chupacabra","lycanitesreborn:spriggan","minecraft:witch","minecraft:spider"}, "shade");
        if (biome.contains("ocean") || biome.contains("river")) return new Palette(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE,
            new String[]{"lycanitesreborn:abaia","lycanitesreborn:silex","lycanitesreborn:grue","minecraft:drowned","minecraft:guardian"}, "shade");
        if (biome.contains("jungle") || biome.contains("forest")) return new Palette(Blocks.MOSSY_STONE_BRICKS, Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE,
            new String[]{"lycanitesreborn:spriggan","lycanitesreborn:chupacabra","lycanitesreborn:maug","minecraft:spider","minecraft:skeleton"}, "behemophet");
        return new Palette(Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.CRACKED_DEEPSLATE_BRICKS,
            new String[]{"lycanitesreborn:grue","lycanitesreborn:maug","lycanitesreborn:cinder","minecraft:zombie","minecraft:cave_spider"}, "shade");
    }
}
