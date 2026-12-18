package com.lycanitesreborn.fabric;

/** Timings use overworld game ticks, independent of daylight and dimension. */
final class HealerMind {
    enum Aid { NONE, PROTECT, WEAKEN, RESCUE, LEAVE }
    record Danger(float life, float hp, int enemies, boolean burning, boolean drowning,
                  boolean poisoned, boolean falling) {
        boolean hazard() { return burning || drowning || poisoned || falling; }
    }

    record Site(String dimension, int x, int y, int z) {
        double distanceSquared(Site other) {
            if (!dimension.equals(other.dimension)) return Double.POSITIVE_INFINITY;
            double dx = x - other.x, dy = y - other.y, dz = z - other.z;
            return dx * dx + dy * dy + dz * dz;
        }
    }

    long lastAid = -10000, retryAfter;
    Site site;
    String incident = "";
    boolean leftDanger;
    private String cause = "";
    private long lastCombat = -10000, exposureStart = -10000, lastExposure = -10000;
    int strikes;
    boolean recovered = true;
    private long recentHit = -10000, windowStart = -10000;
    private float damage;
    private int selfShots;
    boolean escalated;

    void suspendObservation() {
        // Discard the active encounter, retaining rescue history and cooldowns.
        recentHit = windowStart = lastCombat = exposureStart = lastExposure = -10000;
        damage = 0;
        selfShots = 0;
        cause = "";
    }

    void hit(long now, float amount, String source, boolean attacked) {
        if (now - windowStart > 100) {
            damage = 0;
            selfShots = 0;
            windowStart = now;
        }
        damage += amount;
        recentHit = now;
        cause = source;
        if ("self_shot".equals(source)) selfShots++;
        if (attacked) lastCombat = now;
    }

    Aid assess(long now, Danger d, Site here) {
        return assess(now, d, here, 100, () -> 0);
    }

    Aid assess(long now, Danger d, Site here, int chance, java.util.function.IntSupplier roll) {
        if (d.enemies > 0) lastCombat = now;
        if (d.life >= .8 && now - recentHit > 100 && !d.hazard() && d.enemies == 0) {
            recovered = true;
            if (site != null && here.distanceSquared(site) >= 100) leftDanger = true;
        }
        boolean hit = now - recentHit <= 60;
        if (hit || d.hazard() || d.enemies > 0) {
            if (now - lastExposure > 40) exposureStart = now;
            lastExposure = now;
        }
        if (!hit && d.enemies == 0 && !d.hazard()) return Aid.NONE;
        float burst = now - windowStart <= 100 ? damage : 0;
        boolean critical = d.life <= .18 || d.hp <= 3
            || d.life <= .32 && (d.enemies >= 3 || d.hazard() || burst >= 8);
        // Zero disables ordinary aid, including escalation of a pre-config rescue.
        if (chance == 0 && !critical) return Aid.NONE;
        if (chance > 0 && now - lastAid < 1200) {
            // Escalate once if the initial intervention failed to stop a collapse.
            if (!critical || escalated || now - lastAid > 200 || now - lastAid < 10) return Aid.NONE;
            escalated = true;
            return Aid.RESCUE;
        }
        if (!critical && d.life > .35 && !(d.life <= .5 && (burst >= 8 || d.enemies >= 3)))
            return Aid.NONE;
        if (chance > 0 && chance < 100) {
            if (now < retryAfter) return Aid.NONE;
            if (roll.getAsInt() >= chance) {
                retryAfter = now + 1200;
                return Aid.NONE;
            }
        }
        // A replay must match a previous rescue after a safe recovery and a fresh exposure.
        String reason = d.drowning ? "drown" : d.falling ? "fall" : d.burning ? "fire"
            : hit ? cause : "";
        boolean self = reason.equals("self_shot") && selfShots >= 3 && now - windowStart <= 100;
        boolean trap = switch (reason) {
            case "fire", "drown", "fall", "cactus", "sweetBerryBush", "hotFloor", "lava" -> true;
            default -> false;
        };
        boolean replay = recovered && now - exposureStart <= 200 && now - lastCombat > 300 && now - lastAid <= 1800
            && site != null && here.distanceSquared(site) <= 16 && reason.equals(incident)
            && (self || trap && leftDanger);
        if (replay) {
            if (++strikes >= 3) return Aid.LEAVE;
        } else {
            strikes = 0;
            site = here;
            incident = now - lastCombat > 300 ? reason : "";
        }
        leftDanger = false;
        recovered = false;
        lastAid = now;
        escalated = critical;
        if (critical) return Aid.RESCUE;
        return d.enemies >= 2 && !d.hazard() && d.life > .30 ? Aid.WEAKEN : Aid.PROTECT;
    }
}
