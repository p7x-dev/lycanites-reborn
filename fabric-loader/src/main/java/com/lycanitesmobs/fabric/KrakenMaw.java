package com.lycanitesmobs.fabric;

/** Model units are blocks. The vortex sits 27 blocks forward at the waterline. */
final class KrakenMaw {
    static final int OFFSET = 27;
    static final int WATERLINE = 20;
    static final int EMERGE_TICKS = 100;

    static boolean contains(double x, double y, double z, int forwardX, int forwardZ) {
        double depth = x * forwardX + z * forwardZ - OFFSET;
        double side = x * forwardZ - z * forwardX;
        return Math.abs(depth) < 5 && side * side + y * y < 64;
    }
}
