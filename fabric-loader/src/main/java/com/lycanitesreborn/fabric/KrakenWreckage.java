package com.lycanitesreborn.fabric;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

final class KrakenWreckage {
    private KrakenWreckage() {}

    static void generate(ServerWorld world, BlockPos anchor, Direction facing) {
        int baseY = anchor.getY();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        // Broken ribs and torn flesh rise above the waterline as a permanent wreck.
        for (int rib = 0; rib < 5; rib++) {
            int forward = 3 + rib * 3;
            int height = rib % 2 == 0 ? 5 : 3;
            for (int side : new int[]{-1, 1}) {
                for (int y = 0; y <= height; y++) {
                    int lateral = side * (2 + y / 2);
                    int x = anchor.getX() + facing.getOffsetX() * forward + facing.rotateYClockwise().getOffsetX() * lateral;
                    int z = anchor.getZ() + facing.getOffsetZ() * forward + facing.rotateYClockwise().getOffsetZ() * lateral;
                    pos.set(x, baseY + y, z);
                    Block block = y == 0 ? Blocks.NETHER_WART_BLOCK : ((rib + y) % 4 == 0 ? Blocks.SEA_LANTERN : Blocks.BONE_BLOCK);
                    world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
        }
        for (int i = -3; i <= 3; i++) {
            pos.set(anchor.getX() + facing.rotateYClockwise().getOffsetX() * i, baseY, anchor.getZ() + facing.rotateYClockwise().getOffsetZ() * i);
            world.setBlockState(pos, (Math.abs(i) == 3 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE_BRICKS).getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        BlockPos platformPos = anchor.offset(facing, 4);
        world.setBlockState(platformPos, Blocks.PRISMARINE_BRICKS.getDefaultState(), Block.NOTIFY_LISTENERS);
        BlockPos chestPos = platformPos.up();
        world.setBlockState(chestPos, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
        if (world.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of("lycanitesreborn", "chests/kraken/wreckage")), world.random.nextLong());
        }
    }
}
