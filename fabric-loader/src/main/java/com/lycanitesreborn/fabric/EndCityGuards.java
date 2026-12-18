package com.lycanitesreborn.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.HashSet;
import java.util.Set;

final class EndCityGuards extends PersistentState {
    private final Set<Long> visited = new HashSet<>();
    private static final Type<EndCityGuards> TYPE = new Type<>(EndCityGuards::new, EndCityGuards::read, null);

    private static EndCityGuards read(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        var state = new EndCityGuards();
        for (long key : tag.getLongArray("Cities")) state.visited.add(key);
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        tag.putLongArray("Cities", visited.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    static void register() {
        var type = CreatureCatalog.TYPES.entrySet().stream()
            .filter(e -> e.getValue().name().equals("void_aegis")).findFirst().orElseThrow().getKey();
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != World.END || world.getTime() % 40 != 0
                || world.getDifficulty() == Difficulty.PEACEFUL
                || !world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_MOB_SPAWNING)) return;
            for (var player : world.getPlayers()) {
                if (player.isCreative() || player.isSpectator() || !player.isAlive()) continue;
                StructureStart city = world.getStructureAccessor().getStructureContaining(player.getBlockPos(), entry -> entry.matchesKey(StructureKeys.END_CITY));
                if (!city.hasChildren()) continue;
                long key = city.getPos().toLong();
                var state = world.getPersistentStateManager().getOrCreate(TYPE, "lycanites_end_guards");
                if (state.visited.contains(key)) continue;
                var guard = (VoidAegisEntity) type.create(world);
                if (guard == null) continue;
                for (int i = 0; i < 32; i++) {
                    BlockPos pos = player.getBlockPos().add(world.random.nextInt(15)-7, world.random.nextInt(5), world.random.nextInt(15)-7);
                    if (!world.isChunkLoaded(pos) || !city.getBoundingBox().contains(pos)
                        || player.squaredDistanceTo(pos.toCenterPos()) < 16) continue;
                    guard.refreshPositionAndAngles(pos.getX()+.5, pos.getY(), pos.getZ()+.5, 0, 0);
                    if (!world.isSpaceEmpty(guard)) continue;
                    guard.bind(city.getBoundingBox());
                    if (world.spawnEntity(guard)) {
                        state.visited.add(key);
                        state.markDirty();
                    }
                    break;
                }
            }
        });
    }
}
