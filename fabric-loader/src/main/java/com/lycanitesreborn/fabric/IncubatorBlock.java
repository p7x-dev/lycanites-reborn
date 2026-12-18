package com.lycanitesreborn.fabric;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class IncubatorBlock extends Block {
    public IncubatorBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                 BlockHitResult hit) {
        ItemStack held = player.getStackInHand(Hand.MAIN_HAND);
        if (!held.isOf(LycanitesFabric.SPRIGGAN_SPAWN_EGG)) {
            return ActionResult.PASS;
        }
        if (!world.isClient) {
            LycanitesFabric.SprigganEntity spriggan = new LycanitesFabric.SprigganEntity(
                LycanitesFabric.SPRIGGAN,
                world
            );
            spriggan.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                player.getYaw(), 0.0f);
            world.spawnEntity(spriggan);
            if (!player.isCreative()) {
                held.decrement(1);
            }
        }
        return ActionResult.SUCCESS;
    }
}
