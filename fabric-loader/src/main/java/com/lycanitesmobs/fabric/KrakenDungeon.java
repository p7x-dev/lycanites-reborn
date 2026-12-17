package com.lycanitesmobs.fabric;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class KrakenDungeon {
    static final BlockPos CHEST = new BlockPos(0, 65, 50);
    static final BlockPos EXIT = new BlockPos(0, 65, -4);

    static void generate(ServerWorld world) {
        // A flooded throat leads through alternating ribs to the Heart chamber.
        for (int z = -6; z <= 62; z++) {
            int radius = z >= 34 ? 13 : z <= 6 ? 6 : 5 + (int)(2*Math.sin(z*.6));
            int height = z >= 34 ? 13 : 7;
            for (int x = -radius; x <= radius; x++) {
                for (int h = 0; h <= height; h++) {
                    int edge = Math.abs(x);
                    boolean rib = z % 5 == 0 && (edge >= radius-1 || h >= height-1);
                    Block block;
                    boolean arch = z == 34 && (edge >= 5 || h >= 7) || z == 6 && edge >= 4;
                    if (z == -6 || z == 62 || edge == radius || h == 0 || h == height || arch) {
                        block = rib ? Blocks.BONE_BLOCK : h == 0 ? Blocks.POLISHED_BLACKSTONE : Blocks.NETHER_WART_BLOCK;
                    } else if (rib && h > 0) block = h == 3 ? Blocks.SHROOMLIGHT : Blocks.BONE_BLOCK;
                    else if ((z == 15 && x < 1 || z == 25 && x > -1) && h < 6) block = Blocks.BONE_BLOCK;
                    else if (z >= 9 && z <= 30 && h <= 2) block = Blocks.WATER;
                    else if (z >= 34 && h == 1 && (edge == 12 || z == 61)) block = Blocks.SHROOMLIGHT;
                    else if (z > 34 && edge == 8 && z % 8 == 0) block = h == 5 ? Blocks.SHROOMLIGHT : Blocks.CRIMSON_STEM;
                    else continue;
                    world.setBlockState(new BlockPos(x, 64+h, z), block.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
        }
        // An elevated sill at each end keeps the water in the throat.
        for (int z : new int[]{8, 31}) {
            for (int x = z == 8 ? -3 : -5; x <= (z == 8 ? 3 : 5); x++) {
                world.setBlockState(new BlockPos(x, 65, z), Blocks.BONE_BLOCK.getDefaultState());
                world.setBlockState(new BlockPos(x, 66, z), Blocks.BONE_BLOCK.getDefaultState());
                if (Math.abs(x) < 3) world.setBlockState(new BlockPos(x, 65, z == 8 ? 7 : 32), Blocks.BONE_BLOCK.getDefaultState());
            }
        }
        world.setBlockState(EXIT, Blocks.SEA_LANTERN.getDefaultState());
        world.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
    }
}
