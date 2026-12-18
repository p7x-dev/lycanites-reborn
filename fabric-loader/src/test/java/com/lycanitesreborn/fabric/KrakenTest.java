package com.lycanitesreborn.fabric;

import net.minecraft.nbt.NbtCompound;

public final class KrakenTest {
    private record Point(int x, int h, int z) {
        boolean open(boolean swim) {
            var cell = KrakenLayout.cell(x,h,z);
            return cell == KrakenLayout.Cell.AIR || swim && cell == KrakenLayout.Cell.WATER;
        }
    }

    private static void route(int side) {
        var queue = new java.util.ArrayDeque<Point>();
        var seen = new java.util.HashSet<Point>();
        queue.add(new Point(0,1,0));
        while (!queue.isEmpty()) {
            var p = queue.removeFirst();
            if (!seen.add(p)) continue;
            if (p.z == 49 && p.x == 0) return;
            for (int[] step : new int[][]{{1,0},{-1,0},{0,1},{0,-1},{0,0}}) {
                for (int dh=-1; dh<=1; dh++) {
                    var q = new Point(p.x+step[0],p.h+dh,p.z+step[1]);
                    if (side == 0 ? Math.abs(q.x)>1 : side*q.x<0) continue;
                    if (side != 0 && (q.h != 1 || new Point(q.x,0,q.z).open(true))) continue;
                    if (q.h > 1 || !q.open(side==0) || !new Point(q.x,q.h+1,q.z).open(side==0)) continue;
                    queue.add(q);
                }
            }
        }
        throw new AssertionError("Blocked route " + side);
    }

    public static void main(String[] args) {
        for (int side=-1; side<=1; side++) route(side);
        assert KrakenLayout.cell(0,-2,21) == KrakenLayout.Cell.WATER;
        assert KrakenLayout.cell(0,1,21) != KrakenLayout.Cell.AIR;
        for (int x=-22; x<=22; x++) for (int z=-9; z<=68; z++) for (int h=-5; h<=19; h++) {
            if (!new Point(x,h,z).open(true)) continue;
            for (int sign : new int[]{-1,1}) {
                assert KrakenLayout.cell(x+sign,h,z) != KrakenLayout.Cell.VOID;
                assert KrakenLayout.cell(x,h+sign,z) != KrakenLayout.Cell.VOID;
                assert KrakenLayout.cell(x,h,z+sign) != KrakenLayout.Cell.VOID;
            }
        }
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
