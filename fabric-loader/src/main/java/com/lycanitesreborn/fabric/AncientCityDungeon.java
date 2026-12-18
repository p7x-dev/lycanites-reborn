package com.lycanitesreborn.fabric;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.minecraft.world.gen.structure.StructureKeys;
import net.minecraft.registry.tag.TagKey;

/** Adds a four-floor wing while its Ancient City is being generated, independent of player loading. */
final class AncientCityDungeon extends Feature<DefaultFeatureConfig> {
    private static final Feature<DefaultFeatureConfig> FEATURE = Registry.register(Registries.FEATURE,
        Identifier.of(LycanitesFabric.MOD_ID, "ancient_city_dungeon"), new AncientCityDungeon());

    private AncientCityDungeon() { super(DefaultFeatureConfig.CODEC); }

    static void register() {
        var deepDark = BiomeSelectors.tag(TagKey.of(RegistryKeys.BIOME, Identifier.of("minecraft", "is_deep_dark")));
        BiomeModifications.addFeature(deepDark, GenerationStep.Feature.SURFACE_STRUCTURES,
            RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(LycanitesFabric.MOD_ID, "ancient_city_dungeon")));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof PathAwareEntity dead) || !(dead.getWorld() instanceof ServerWorld world)) return;
            String bossTag = dead.getCommandTags().stream().filter(tag -> tag.startsWith("lc.city.boss.")).findFirst().orElse(null);
            if (bossTag != null) {
                DungeonLoot.drop(world, dead, source, "bosses/ancient_city");
                for (ServerPlayerEntity player : world.getPlayers())
                    if (player.squaredDistanceTo(dead) < 96 * 96) grant(player, "ancient_city");
                return;
            }
            String floorTag = dead.getCommandTags().stream().filter(tag -> tag.startsWith("lc.city.")).findFirst().orElse(null);
            if (floorTag == null) return;
            int floor;
            try { floor = Integer.parseInt(floorTag.substring(floorTag.lastIndexOf('.') + 1)); }
            catch (NumberFormatException ignored) { return; }
            var area = new Box(dead.getX() - 12, dead.getY() - 5, dead.getZ() - 12,
                dead.getX() + 12, dead.getY() + 5, dead.getZ() + 12);
            boolean cleared = world.getEntitiesByClass(PathAwareEntity.class, area,
                mob -> mob.isAlive() && mob.getCommandTags().contains(floorTag)).isEmpty();
            if (cleared) for (ServerPlayerEntity player : world.getPlayers())
                if (player.squaredDistanceTo(dead) < 32 * 32) grant(player, "ancient_city_floor_" + (floor + 1));
        });
    }

    @Override public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        if (world.toServerWorld().getRegistryKey() != World.OVERWORLD) return false;
        BlockPos probe = context.getOrigin();
        StructureStart city = findCity(world, probe);
        if (city == null || city.getPos().x != new ChunkPos(probe).x || city.getPos().z != new ChunkPos(probe).z) return false;
        return buildWing(world, city.getBoundingBox(), city.getPos().toLong(), context.getRandom());
    }

    private static StructureStart findCity(StructureWorldAccess world, BlockPos origin) {
        ChunkPos chunk = new ChunkPos(origin);
        int minX = chunk.getStartX(), minZ = chunk.getStartZ();
        var accessor = world.toServerWorld().getStructureAccessor();
        for (int x = minX + 2; x < minX + 16; x += 6)
            for (int z = minZ + 2; z < minZ + 16; z += 6)
                for (int y = Math.max(world.getBottomY() + 8, -56); y <= Math.min(origin.getY(), 48); y += 8) {
                    var start = accessor.getStructureContaining(new BlockPos(x, y, z), key -> key.matchesKey(StructureKeys.ANCIENT_CITY));
                    if (start.hasChildren() && start.getPos().x == chunk.x && start.getPos().z == chunk.z) return start;
                }
        return null;
    }

    private static boolean buildWing(StructureWorldAccess world, BlockBox city, long cityId, Random random) {
        int y = Math.max(world.getBottomY() + 8, city.getMinY() + 2);
        BlockPos center = city.getCenter();
        int[][] sides = {{0,-1},{1,0},{0,1},{-1,0}};
        int start = random.nextInt(sides.length);
        for (int i = 0; i < sides.length; i++) {
            int[] d = sides[(start + i) % sides.length];
            for (int offset = -24; offset <= 24; offset += 8) {
                int cx = (d[0] < 0 ? city.getMinX() - 18 : d[0] > 0 ? city.getMaxX() + 18 : center.getX()) - d[1] * offset;
                int cz = (d[1] < 0 ? city.getMinZ() - 18 : d[1] > 0 ? city.getMaxZ() + 18 : center.getZ()) + d[0] * offset;
                BlockPos origin = new BlockPos(cx, y, cz);
                if (!safe(world, origin, city) || !openToCity(world, origin, d, city)) continue;
                for (int step = 1; step <= 18; step++) for (int lane = -1; lane <= 1; lane++) for (int h = 0; h <= 3; h++) {
                    BlockPos p = origin.add(lane * d[1] - step * d[0], h, lane * d[0] - step * d[1]);
                    world.setBlockState(p, (h == 0 || h == 3 ? Blocks.POLISHED_DEEPSLATE : Blocks.AIR).getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                buildFloors(world, origin, d[0], d[1], cityId, random);
                LycanitesFabric.LOGGER.info("Generated four-floor dungeon at {} beside Ancient City {}", origin, cityId);
                return true;
            }
        }
        return false;
    }

    private static boolean openToCity(StructureWorldAccess world, BlockPos origin, int[] direction, BlockBox city) {
        for (int step = 0; step <= 5; step++) for (int lane = -1; lane <= 1; lane++) for (int h = 1; h <= 3; h++) {
            int x = origin.getX() - 18 * direction[0] - step * direction[0] + lane * direction[1];
            int z = origin.getZ() - 18 * direction[1] - step * direction[1] - lane * direction[0];
            BlockPos pos = new BlockPos(x, origin.getY() + h, z);
            if (!city.contains(pos) || !world.isAir(pos)) return false;
        }
        return true;
    }

    private static boolean safe(StructureWorldAccess world, BlockPos origin, BlockBox city) {
        for (int dx = -8; dx <= 8; dx += 4) for (int dz = -8; dz <= 8; dz += 4) for (int dy = 0; dy < 29; dy += 4) {
            BlockPos pos = origin.add(dx, dy, dz);
            if (!world.isValidForSetBlock(pos) || !world.getWorldBorder().contains(pos)) return false;
            StructureStart structure = world.toServerWorld().getStructureAccessor().getStructureContaining(pos, key -> true);
            if (structure.hasChildren() && !structure.getBoundingBox().equals(city)) return false;
        }
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) for (int y = 0; y < 29; y++) {
            Block block = world.getBlockState(origin.add(x, y, z)).getBlock();
            if (block != Blocks.AIR && block != Blocks.DEEPSLATE && block != Blocks.COBBLED_DEEPSLATE && block != Blocks.TUFF
                    && block != Blocks.SCULK && block != Blocks.SCULK_VEIN && block != Blocks.GRAVEL && block != Blocks.REINFORCED_DEEPSLATE) return false;
        }
        return true;
    }

    private static void buildFloors(StructureWorldAccess world, BlockPos origin, int outwardX, int outwardZ, long cityId, Random random) {
        String[] minions = {"lycanitesreborn:grue", "lycanitesreborn:void_aegis", "lycanitesreborn:cinder", "lycanitesreborn:void_morock"};
        String[] vanilla = {"minecraft:cave_spider", "minecraft:skeleton", "minecraft:zombie", "minecraft:spider"};
        int radius = 7;
        for (int floor = 0; floor < 4; floor++) {
            int y = floor * 7;
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) for (int h = 0; h <= 5; h++) {
                boolean edge = Math.abs(x) == radius || Math.abs(z) == radius || h == 5;
                Block block = edge ? (floor == 3 ? Blocks.REINFORCED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS)
                    : (h == 0 && !(x == 0 && z == 0) ? Blocks.POLISHED_DEEPSLATE : Blocks.AIR);
                world.setBlockState(origin.add(x, y + h, z), block.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            for (int h = 0; h < 5; h++) world.setBlockState(origin.add(0, y + h, 0), Blocks.SCAFFOLDING.getDefaultState(), Block.NOTIFY_LISTENERS);
            for (int lane = -1; lane <= 1; lane++) for (int h = 1; h <= 3; h++)
                world.setBlockState(origin.add(lane * outwardZ - outwardX * radius, y + h, lane * outwardX - outwardZ * radius), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            BlockPos lantern = origin.add(-5, y + 3, -5);
            world.setBlockState(lantern, floor == 0 ? Blocks.SOUL_LANTERN.getDefaultState() : Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            String city = Long.toString(cityId, 36), floorTag = "lc.city." + city + "." + floor;
            int population = DungeonConfig.ancientCityMobs();
            int lycanites = Math.min(population, DungeonConfig.ancientCityLycanites());
            BlockPos center = origin.add(0, y + 1, 0);
            for (int mob = 0; mob < population; mob++) {
                String type = mob < lycanites ? minions[mob % minions.length] : vanilla[(mob - lycanites) % vanilla.length];
                spawn(world, DungeonConfig.spawnPoint(random, center, mob), type, floorTag);
            }
            if (floor == 3) spawn(world, origin.add(-2, y + 1, 2), "amalgalich", "lc.city.boss." + city);
            BlockPos chest = origin.add(5, y + 1, 5);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
            if (world.getBlockEntity(chest) instanceof ChestBlockEntity blockEntity)
                blockEntity.setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE,
                    Identifier.of(LycanitesFabric.MOD_ID, "chests/ancient_city/floor_" + (floor + 1))), random.nextLong());
        }
    }

    private static void spawn(StructureWorldAccess world, BlockPos pos, String id, String tag) {
        var type = Registries.ENTITY_TYPE.get(Identifier.of(id));
        if (type.create(world.toServerWorld()) instanceof PathAwareEntity entity) {
            entity.refreshPositionAndAngles(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
            if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down()) || !world.isSpaceEmpty(entity)) return;
            entity.setPersistent();
            entity.initialize(world, world.getLocalDifficulty(pos), net.minecraft.entity.SpawnReason.STRUCTURE, null);
            entity.addCommandTag(tag);
            world.spawnEntity(entity);
        }
    }

    private static void grant(ServerPlayerEntity player, String advancement) {
        var entry = player.getServerWorld().getServer().getAdvancementLoader().get(Identifier.of(LycanitesFabric.MOD_ID, "dungeon/" + advancement));
        if (entry != null) player.getAdvancementTracker().grantCriterion(entry, "earned");
    }
}
