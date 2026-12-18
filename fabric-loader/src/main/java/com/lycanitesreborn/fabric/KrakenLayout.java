package com.lycanitesreborn.fabric;

/** Local height zero is the dry floor. Only the central swim tunnel dips below it. */
final class KrakenLayout {
    static final int WIDTH = 22, START = -9, END = 68, LOW = -5, HIGH = 27;
    enum Cell { VOID, AIR, WATER, MUSCLE, TENDON, RIB, VEIN, LAMP, FLOOR }

    private static boolean chamber(int x, int h, int z, int rx, int height, int rz) {
        return x*x/(double)(rx*rx) + z*z/(double)(rz*rz)
            + h*h/(double)(height*height) < 1;
    }

    static boolean hollow(int x, int h, int z) {
        int side = Math.abs(x);
        if (h <= 0) return h >= -3 && side <= 2 && z >= 10 && z <= 32;
        // The main gut is a tall, broad multi-level hall. The chest chamber remains
        // a separate upper pocket, joined by the winding side galleries below.
        if (chamber(x,h,z-2,10,25,34) || chamber(x,h,z-50,17,17,17)) return true;
        if ((z >= 6 && z <= 13 || z >= 29 && z <= 38) && side <= 5 && h <= 6) return true;
        if (z < 8 || z > 34) return false;
        int offset = Math.min(13, 3 + Math.min(z-8,34-z));
        return Math.abs(side-offset) <= 2 && h <= 5
            || chamber(side-13,h,z-21,8,11,9);
    }

    static Cell cell(int x, int h, int z) {
        int side = Math.abs(x);
        if (hollow(x,h,z)) {
            if (h <= 0) return Cell.WATER;
            // Pairs of curved supports leave a clear central lane around the altar.
            if (z >= 40 && z <= 60 && z % 10 == 0 && h < 13
                    && Math.abs(side - (10 - h*h/24)) <= 1) {
                return h == 4 || h == 10 ? Cell.LAMP : Cell.RIB;
            }
            return Cell.AIR;
        }
        // Seal every exposed face, including ceilings above the flooded shortcut.
        if (hollow(x,h+1,z)) {
            if (h < 0) return z % 4 == 0 && x == 0 ? Cell.LAMP : Cell.FLOOR;
            if (z >= 35 && Math.abs(x*x+(z-50)*(z-50)-64) < 7) return Cell.VEIN;
            if (z >= 8 && z <= 34 && side > 4 && side == Math.min(13,3+Math.min(z-8,34-z))) return Cell.VEIN;
            return Cell.FLOOR;
        }
        if (!(hollow(x+1,h,z) || hollow(x-1,h,z) || hollow(x,h,z+1) || hollow(x,h,z-1)
                || hollow(x,h-1,z))) return Cell.VOID;
        if ((h == 3 || h < 0) && z % 5 == 0) return Cell.LAMP;
        if (Math.floorMod(z+h/5,6) == 0) return Cell.RIB;
        if (h == 2 + Math.floorMod(z/3,3)) return Cell.VEIN;
        return Math.floorMod(side+z+2*h,9) < 3 ? Cell.TENDON : Cell.MUSCLE;
    }
}
