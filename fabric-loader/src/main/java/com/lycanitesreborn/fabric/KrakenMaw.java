package com.lycanitesreborn.fabric;

/** Model units are blocks. The vortex sits 54 blocks forward at the waterline. */
final class KrakenMaw {
    static final int OFFSET = 54;
    static final int WATERLINE = 40;
    static final int SUBMERGED = 8; // Offset from the waterline to the base of the central hitbox.
    static final int EMERGE_TICKS = 100;

    static boolean contains(double x, double y, double z, int forwardX, int forwardZ) {
        double depth = x * forwardX + z * forwardZ - OFFSET;
        double side = x * forwardZ - z * forwardX;
        return Math.abs(depth) < 7 && side * side + y * y < 144;
    }
}
