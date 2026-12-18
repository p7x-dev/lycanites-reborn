package com.lycanitesreborn.fabric;

import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.particle.DustParticleEffect;
import org.joml.Vector3f;

final class NaxirisFlight {
    private static final WeakHashMap<Entity, NaxirisFlight> FLIGHTS = new WeakHashMap<>();
    private static final DustParticleEffect JADE = new DustParticleEffect(new Vector3f(.22f, 1f, .4f), .68f);
    private static final DustParticleEffect VOID = new DustParticleEffect(new Vector3f(.62f, .2f, 1f), .75f);
    private int tick = -1;
    private double speed;
    private float impulse;

    static void update(Entity mob, double dx, double dy, double dz) {
        var flight = FLIGHTS.computeIfAbsent(mob, ignored -> new NaxirisFlight());
        if (flight.tick == mob.age) return;
        double speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
        boolean continuous = flight.tick >= 0 && mob.age - flight.tick == 2 && speed < 2;
        flight.impulse = continuous
            ? Math.max(flight.impulse * .68f, (float)Math.clamp((speed - flight.speed) * 9, 0, 1)) : 0;
        flight.tick = mob.age;
        flight.speed = speed;
        if (mob.isOnGround()) return;
        double phase = (mob.age + mob.getId()) * .16;
        for (int side = -1; side <= 1; side += 2) {
            double angle = side * phase + side * 1.57;
            double radius = mob.getHeight() * (side > 0 ? 15 : 23) / 52;
            double x = radius * Math.cos(angle), z = radius * Math.sin(angle);
            mob.getWorld().addParticle(side > 0 ? JADE : VOID,
                mob.getX() + x, mob.getBodyY(.01), mob.getZ() + z,
                -.08 * x - side * .06 * z, .12 + flight.impulse * .08, -.08 * z + side * .06 * x);
        }
    }

    static float thrust(Entity mob, float age) {
        var flight = FLIGHTS.get(mob);
        if (flight == null || mob.isOnGround()) return 0;
        return flight.impulse * Math.clamp(1f - .16f * (age - flight.tick), 0f, 1f);
    }
}
