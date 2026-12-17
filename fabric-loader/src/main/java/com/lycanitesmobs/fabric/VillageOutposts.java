package com.lycanitesmobs.fabric;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

/** Small, rare Lycanite hunter shelters that can fit into open space in a village. */
final class VillageOutposts extends PersistentState {
    private static final Type<VillageOutposts> TYPE = new Type<>(VillageOutposts::new, VillageOutposts::read, null);
    private final Set<Long> villages = new HashSet<>();

    private static VillageOutposts read(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        var state = new VillageOutposts();
        for (long village : tag.getLongArray("Villages")) state.villages.add(village);
        return state;
    }

    @Override public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        tag.putLongArray("Villages", villages.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (!(world instanceof ServerWorld w) || w.getRegistryKey() != World.OVERWORLD
                    || w.getTime() % 200 != 0 || w.getDifficulty() == Difficulty.PEACEFUL) return;
            var state = w.getPersistentStateManager().getOrCreate(TYPE, "lycanites_village_outposts");
            for (var player : w.getPlayers()) {
                if (!player.isAlive() || player.isSpectator() || w.random.nextInt(6) != 0) continue;
                var village = w.getStructureAccessor().getStructureContaining(player.getBlockPos(), key ->
                    key.getKey().map(registryKey -> registryKey.getValue().getPath().startsWith("village_"))
                        .orElse(false));
                if (!village.hasChildren() || !village.getBoundingBox().contains(player.getBlockPos())) continue;
                long id = village.getPos().toLong();
                if (state.villages.contains(id)) continue;
                var site = findSite(w, village.getBoundingBox());
                if (site == null) continue;
                build(w, site);
                state.villages.add(id);
                state.markDirty();
                break;
            }
        });
    }

    private static BlockPos findSite(ServerWorld world, net.minecraft.util.math.BlockBox bounds) {
        for (int attempt = 0; attempt < 24; attempt++) {
            int x = bounds.getMinX() + 4 + world.random.nextInt(Math.max(1, bounds.getBlockCountX() - 8));
            int z = bounds.getMinZ() + 4 + world.random.nextInt(Math.max(1, bounds.getBlockCountZ() - 8));
            var pos = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (pos.getY() < world.getBottomY() + 2 || pos.getY() > world.getTopY() - 6) continue;
            if (!world.isChunkLoaded(pos) || !world.getWorldBorder().contains(pos)) continue;
            Block ground = world.getBlockState(pos.down()).getBlock();
            if (ground != Blocks.GRASS_BLOCK && ground != Blocks.DIRT && ground != Blocks.COARSE_DIRT
                    && ground != Blocks.PODZOL && ground != Blocks.GRAVEL && ground != Blocks.DIRT_PATH) continue;
            boolean clear = true;
            for (int dx = -3; dx <= 3 && clear; dx++) for (int dz = -3; dz <= 3 && clear; dz++) {
                var floor = pos.add(dx, 0, dz);
                if (!world.isChunkLoaded(floor) || !bounds.contains(floor)) { clear = false; break; }
                var block = world.getBlockState(floor.down()).getBlock();
                if (block != Blocks.GRASS_BLOCK && block != Blocks.DIRT && block != Blocks.COARSE_DIRT
                        && block != Blocks.PODZOL && block != Blocks.GRAVEL && block != Blocks.DIRT_PATH) {
                    clear = false;
                    break;
                }
                for (int dy = 0; dy <= 4; dy++) {
                    var state = world.getBlockState(floor.up(dy));
                    if (!state.isAir() && !state.isReplaceable()) { clear = false; break; }
                }
            }
            if (clear) return pos;
        }
        return null;
    }

    private static void build(ServerWorld world, BlockPos origin) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
            world.setBlockState(origin.add(x, 0, z), Blocks.COBBLESTONE.getDefaultState(), Block.NOTIFY_LISTENERS);

        for (int x : new int[]{-2, 2}) for (int z : new int[]{-2, 2})
            for (int y = 1; y <= 3; y++)
                world.setBlockState(origin.add(x, y, z), Blocks.SPRUCE_LOG.getDefaultState(), Block.NOTIFY_LISTENERS);

        for (int x = -1; x <= 1; x++) {
            world.setBlockState(origin.add(x, 1, -2), Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(origin.add(x, 2, -2), Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        for (int z : new int[]{-1, 0, 1}) for (int side : new int[]{-2, 2})
            world.setBlockState(origin.add(side, 2, z), Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);

        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++)
            world.setBlockState(origin.add(x, 4, z), Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(origin.add(-1, 3, 0), Blocks.LANTERN.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(origin.add(1, 1, 1), Blocks.CRAFTING_TABLE.getDefaultState(), Block.NOTIFY_LISTENERS);

        var chest = origin.add(0, 1, -1);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
        if (world.getBlockEntity(chest) instanceof net.minecraft.block.entity.ChestBlockEntity blockEntity)
            blockEntity.setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE,
                Identifier.of(LycanitesFabric.MOD_ID, "chests/village_outpost")), world.random.nextLong());
    }
}
