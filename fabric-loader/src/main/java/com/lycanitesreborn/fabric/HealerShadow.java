package com.lycanitesreborn.fabric;

import net.minecraft.entity.ai.FuzzyTargeting;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;

/** Server-only presence. Never creates an entity or a chunk ticket. */
final class HealerShadow {
    static void tick(ServerWorld world, HealerWorld state) {
        String dimension = world.getRegistryKey().getValue().toString();
        BlockPos anchor = state.shadows.get(dimension);
        if (anchor == null || !dark(world, anchor) || !watched(world, anchor)) {
            if (anchor == null && world.getServer().getOverworld().getTime() % 40 != 0) return;
            BlockPos replacement = null;
            for (var player : world.getPlayers()) {
                if (!DarkHealer.eligible(player)) continue;
                replacement = find(world, player.getBlockPos());
                if (replacement != null) break;
            }
            if (replacement == null) {
                if (state.shadows.remove(dimension) != null) state.markDirty();
                return;
            }
            anchor = replacement;
            state.shadows.put(dimension, anchor);
            state.markDirty();
        }
        var center = Vec3d.ofCenter(anchor);
        var nearby = world.getEntitiesByClass(PathAwareEntity.class, new Box(anchor).expand(6),
            mob -> mob.isAlive() && !mob.isAiDisabled() && !mob.hasPassengers()
                && !mob.isLeashed() && mob.squaredDistanceTo(center) < 36);
        for (var mob : nearby) {
            var nav = mob.getNavigation();
            var target = nav.getTargetPos();
            if (!nav.isIdle() && target != null && target.getSquaredDistance(anchor) > 36
                    && Vec3d.ofCenter(target).subtract(center).dotProduct(mob.getPos().subtract(center)) > 0) continue;
            var escape = FuzzyTargeting.findFrom(mob, 9, 4, center);
            if (escape != null && escape.squaredDistanceTo(center) > mob.squaredDistanceTo(center))
                nav.startMovingTo(escape.x, escape.y, escape.z, 1.25);
        }
    }

    private static boolean watched(ServerWorld world, BlockPos anchor) {
        for (var player : world.getPlayers()) {
            if (DarkHealer.eligible(player) && player.getBlockPos().getSquaredDistance(anchor) <= 400) return true;
        }
        return false;
    }

    private static BlockPos find(ServerWorld world, BlockPos origin) {
        // Zero in both light channels is the absolute minimum. Search each cell once.
        var pos = new BlockPos.Mutable();
        for (int radius = 4; radius <= 12; radius++) {
            for (int offset = -radius; offset < radius; offset++) {
                for (int side = 0; side < 4; side++) {
                    int x = switch (side) { case 0 -> radius; case 1 -> -offset; case 2 -> -radius; default -> offset; };
                    int z = switch (side) { case 0 -> offset; case 1 -> radius; case 2 -> -offset; default -> -radius; };
                    for (int dy = 0; dy <= 8; dy++) {
                        int y = dy % 2 == 0 ? dy / 2 : -(dy + 1) / 2;
                        pos.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                        if (dark(world, pos)) return pos.toImmutable();
                    }
                }
            }
        }
        return null;
    }

    private static boolean dark(ServerWorld world, BlockPos pos) {
        if (!world.isChunkLoaded(pos) || !world.getWorldBorder().contains(pos)) return false;
        for (int i = 0; i <= 2; i++) {
            var block = pos.up(i);
            if (world.isOutOfHeightLimit(block) || !world.isAir(block)
                || world.getLightLevel(LightType.SKY, block) != 0
                || world.getLightLevel(LightType.BLOCK, block) != 0) return false;
        }
        return true;
    }
}
