package com.lycanitesmobs.fabric;

import net.minecraft.nbt.NbtCompound;

public final class KrakenTest {
    public static void main(String[] args) {
        for (int sign : new int[]{-1, 1}) {
            assert KrakenMaw.contains(sign*54, 0, 0, sign, 0);
            assert KrakenMaw.contains(0, -2, sign*54, 0, sign);
            assert !KrakenMaw.contains(0, 0, -sign*54, 0, sign);
            assert !KrakenMaw.contains(13, 0, sign*54, 0, sign);
            assert !KrakenMaw.contains(sign*54, 13, 0, sign, 0);
            assert !KrakenMaw.contains(sign*76, 0, 0, sign, 0);
        }
        var state = new KrakenState();
        var id = state.data.getUuid("Identity");
        state.data.putLong("Inside.player", 123);
        for (int i=0; i<650; i++) assert !state.maySubmerge(false);
        var resumed = KrakenState.read(state.writeNbt(new NbtCompound(), null), null);
        assert resumed.data.getUuid("Identity").equals(id);
        assert resumed.data.getLong("Inside.player") == 123;
        resumed.data.remove("Inside.player");
        for (int i=0; i<599; i++) assert !resumed.maySubmerge(false);
        assert resumed.maySubmerge(false);
        assert !resumed.maySubmerge(true);
        resumed.data.putBoolean("Defeated", true);
        assert KrakenState.read(resumed.writeNbt(new NbtCompound(), null), null).data.getBoolean("Defeated");
    }
}
