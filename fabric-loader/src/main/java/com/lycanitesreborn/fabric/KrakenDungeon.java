package com.lycanitesreborn.fabric;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.nbt.NbtCompound;

final class KrakenDungeon {
    static final BlockPos CHEST = new BlockPos(0, 65, 50);
    static final BlockPos EXIT = new BlockPos(0, 65, -4);
    static final int VERSION = 3;

    static void generate(ServerWorld world, boolean replaceOld) {
        var pos = new BlockPos.Mutable();
        for (int z = KrakenLayout.START; z <= KrakenLayout.END; z++) {
            for (int x = -KrakenLayout.WIDTH; x <= KrakenLayout.WIDTH; x++) {
                for (int h = KrakenLayout.LOW; h <= KrakenLayout.HIGH; h++) {
                    var cell = KrakenLayout.cell(x,h,z);
                    pos.set(x,64+h,z);
                    Block block = switch (cell) {
                        case VOID, AIR -> Blocks.AIR;
                        case WATER -> Blocks.WATER;
                        case MUSCLE -> Blocks.NETHER_WART_BLOCK;
                        case TENDON -> Blocks.CRIMSON_HYPHAE;
                        case RIB -> Blocks.BONE_BLOCK;
                        case FLOOR -> Blocks.POLISHED_BLACKSTONE;
                        case VEIN -> Blocks.RED_NETHER_BRICKS;
                        case LAMP -> Blocks.SHROOMLIGHT;
                    };
                    if (block == Blocks.AIR && (!replaceOld || h < 0 || h > 13 || Math.abs(x)>13 || z < -6 || z > 62)) continue;
                    world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
        }
        world.setBlockState(EXIT, Blocks.SEA_LANTERN.getDefaultState());
        world.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        // Three broad, contiguous platforms are carved into the enlarged gut.
        // A 3x3 scaffold shaft and repeated side openings link all levels.
        for (int level = 0; level < 3; level++) {
            int y = 69 + level * 7;
            for (int z = 9; z <= 34; z++) for (int x = -9; x <= 9; x++) {
                if (Math.abs(x) <= 1 && z >= 18 && z <= 23) continue;
                if (Math.floorMod(x + z * 2 + level * 3, 13) == 0) continue;
                world.setBlockState(new BlockPos(x,y,z),
                    (Math.abs(x) == 9 || z == 9 || z == 34 ? Blocks.BONE_BLOCK : Blocks.POLISHED_BLACKSTONE_BRICKS).getDefaultState(),
                    Block.NOTIFY_LISTENERS);
                for (int clear = 1; clear <= 5; clear++)
                    world.setBlockState(new BlockPos(x,y+clear,z), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            for (int h = 1; h <= 5; h++) for (int z = 18; z <= 23; z++)
                world.setBlockState(new BlockPos(0,y+h,z), Blocks.SCAFFOLDING.getDefaultState(), Block.NOTIFY_LISTENERS);
            placeLootChest(world, new BlockPos(level == 2 ? 0 : (level == 0 ? -6 : 6),y+1,level == 2 ? 28 : 12+level*10),
                level == 0 ? "level_one" : level == 1 ? "level_two" : "level_three");
        }
    }

    private static void placeLootChest(ServerWorld world, BlockPos pos, String table) {
        world.setBlockState(pos, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
        if (world.getBlockEntity(pos) instanceof net.minecraft.block.entity.ChestBlockEntity chest)
            chest.setLootTable(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.LOOT_TABLE,
                Identifier.of("lycanitesreborn", "chests/kraken/"+table)), world.random.nextLong());
    }

    static void pulse(ServerWorld world, boolean fighting) {
        int period = fighting ? 24 : 48;
        int phase = world.getServer().getTicks() % period;
        if (phase == 0 || phase == 8) {
            for (var player : world.getPlayers()) {
                player.playSoundToPlayer(SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.AMBIENT,
                    phase == 0 ? .55f : .28f, fighting ? 1.15f : .8f);
            }
        }
        // A pair of luminous pulses follows the two dry paths into the arena.
        int z = 8 + phase * 28 / period;
        int side = Math.min(13, 3 + Math.min(z-8, 34-z));
        for (int sign : new int[]{-1,1}) {
            world.spawnParticles(ParticleTypes.CRIMSON_SPORE, .5+sign*side,65.3,z+.5,12,.5,.4,.7,.01);
            world.spawnParticles(ParticleTypes.END_ROD, .5+sign*side,65.2,z+.5,3,.32,.1,.4,.01);
        }
    }

    static void waves(ServerWorld world, NbtCompound state) {
        if (state.getBoolean("Defeated")) return;
        for (int room = 0; room < 3; room++) {
            int z = 13 + room * 12;
            String key = "KrakenWave" + room;
            if (state.getBoolean(key) || world.getPlayers().stream().noneMatch(p -> p.squaredDistanceTo(.5,65,z) < 18*18)) continue;
            String[] mobs = switch (room) {
                case 0 -> new String[]{"lycanitesreborn:grue", "minecraft:drowned", "lycanitesreborn:cinder"};
                case 1 -> new String[]{"lycanitesreborn:aspid", "minecraft:spider", "lycanitesreborn:chupacabra"};
                default -> new String[]{"lycanitesreborn:wraith", "minecraft:skeleton", "lycanitesreborn:reaver"};
            };
            int levelY = 70 + room * 7;
            var lycanites = java.util.Arrays.stream(mobs).filter(name -> name.startsWith("lycanitesreborn:")).toArray(String[]::new);
            var vanilla = java.util.Arrays.stream(mobs).filter(name -> name.startsWith("minecraft:")).toArray(String[]::new);
            int population = DungeonConfig.krakenMobs();
            int modded = Math.min(population, DungeonConfig.krakenLycanites());
            var center = new net.minecraft.util.math.BlockPos(0, levelY, z + 2);
            for (int i = 0; i < population; i++) {
                String[] pool = i < modded ? lycanites : vanilla;
                if (pool.length == 0) continue;
                var pos = DungeonConfig.spawnPoint(world.random, center, i);
                spawn(world, pool[world.random.nextInt(pool.length)], pos.getX(), pos.getY(), pos.getZ());
            }
            if (room > 0) spawn(world, room == 1 ? "ettin" : "wraith", 0,levelY,z+5);
            state.putBoolean(key,true);
        }
    }

    private static Identifier entityId(String name) {
        return name.indexOf(':') >= 0 ? Identifier.of(name) : Identifier.of("lycanitesreborn", name);
    }

    private static void spawn(ServerWorld world, String name, double x, double y, double z) {
        var type=Registries.ENTITY_TYPE.get(entityId(name));
        if (type == EntityType.PIG) return;
        var mob=type.create(world);
        if (!(mob instanceof PathAwareEntity creature)) return;
        creature.refreshPositionAndAngles(x,y,z,world.random.nextFloat()*360,0);
        var pos = creature.getBlockPos();
        if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down()) || !world.isSpaceEmpty(creature)) return;
        creature.setPersistent();
        creature.initialize(world,world.getLocalDifficulty(creature.getBlockPos()), net.minecraft.entity.SpawnReason.EVENT,null);
        world.spawnEntity(creature);
    }
}
