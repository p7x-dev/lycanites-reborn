package com.lycanitesmobs.fabric;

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
        placeLootChest(world, new BlockPos(0,77,16), "level_one");
        placeLootChest(world, new BlockPos(0,84,28), "level_two");
        placeLootChest(world, new BlockPos(0,91,40), "level_three");
        // Two elevated galleries turn the old single chamber into a stacked descent.
        for (int level = 1; level <= 2; level++) {
            int y = 69 + level * 7;
            for (int z = 9; z <= 34; z++) for (int x = -9; x <= 9; x++) {
                if (Math.abs(x) < 3 || Math.floorMod(x + z + level * 3, 5) == 0) continue;
                if (KrakenLayout.hollow(x, y - 64, z))
                    world.setBlockState(new BlockPos(x,y,z), Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }

    private static void placeLootChest(ServerWorld world, BlockPos pos, String table) {
        world.setBlockState(pos, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
        if (world.getBlockEntity(pos) instanceof net.minecraft.block.entity.ChestBlockEntity chest)
            chest.setLootTable(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.LOOT_TABLE,
                Identifier.of("lycanitesmobs", "chests/kraken/"+table)), world.random.nextLong());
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
                case 0 -> new String[]{"grue", "maug", "cinder"};
                case 1 -> new String[]{"aspid", "dawon", "chupacabra"};
                default -> new String[]{"wraith", "reaver", "rahovart"};
            };
            for (int i=0;i<mobs.length;i++) spawn(world,mobs[i],(i-1)*3.0,65,z+2);
            if (room > 0) spawn(world, room == 1 ? "ettin" : "apollyon", 0,65,z+5);
            state.putBoolean(key,true);
        }
    }

    private static void spawn(ServerWorld world, String name, double x, double y, double z) {
        var type=Registries.ENTITY_TYPE.get(Identifier.of("lycanitesmobs",name));
        if (type == EntityType.PIG) return;
        var mob=type.create(world);
        if (!(mob instanceof PathAwareEntity creature)) return;
        creature.refreshPositionAndAngles(x,y,z,world.random.nextFloat()*360,0);
        creature.setPersistent();
        creature.initialize(world,world.getLocalDifficulty(creature.getBlockPos()), net.minecraft.entity.SpawnReason.EVENT,null);
        world.spawnEntity(creature);
    }
}
