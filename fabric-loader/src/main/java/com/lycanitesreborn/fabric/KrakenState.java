package com.lycanitesreborn.fabric;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/** One encounter for the entire save, even while the surface entity is unloaded. */
final class KrakenState extends PersistentState {
    private static final Type<KrakenState> TYPE = new Type<>(KrakenState::new, KrakenState::read, null);
    final NbtCompound data;
    int unattendedTicks;

    boolean maySubmerge(boolean nearby) {
        if (nearby || data.getBoolean("Defeated") || data.getKeys().stream().anyMatch(k -> k.startsWith("Inside."))) {
            unattendedTicks = 0;
            return false;
        }
        unattendedTicks += 4;
        return unattendedTicks >= 2400;
    }
    KrakenState() {
        this(new NbtCompound());
    }

    private KrakenState(NbtCompound data) {
        this.data = data;
        if (!data.containsUuid("Identity")) data.putUuid("Identity", UUID.randomUUID());
    }

    static KrakenState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, "lycanites_kraken");
    }

    static KrakenState read(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        return new KrakenState(tag.getCompound("Encounter"));
    }

    @Override
    public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        tag.put("Encounter", data.copy());
        return tag;
    }
}
