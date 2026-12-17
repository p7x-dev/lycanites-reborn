package com.lycanitesmobs.fabric;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;

final class KrakenDungeon {
    static final BlockPos CHEST = new BlockPos(0, 65, 50);
    static final BlockPos EXIT = new BlockPos(0, 65, -4);
    static final int VERSION = 2;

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
}
