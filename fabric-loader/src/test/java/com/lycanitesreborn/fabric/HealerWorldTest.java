package com.lycanitesreborn.fabric;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;

public final class HealerWorldTest {
    public static void main(String[] args) throws Exception {
        var config = java.nio.file.Files.createTempDirectory("healer-test").resolve("dark_healer.json");
        assert HealerConfig.load(config) == 100;
        java.nio.file.Files.writeString(config, "{\"chancePercent\": 0}");
        assert HealerConfig.load(config) == 0;
        java.nio.file.Files.delete(config);
        java.nio.file.Files.delete(config.getParent());
        var zero = new HealerWorld();
        zero.chancePercent = 0;
        var site = new HealerMind.Site("overworld", 0, 60, 0);
        var injury = new HealerMind.Danger(.35f, 7, 1, false, false, false, false);
        var lethal = new HealerMind.Danger(.1f, 2, 1, false, false, false, false);
        var first = new HealerMind();
        assert zero.decide(first, 4, injury, site, () -> 0) == HealerMind.Aid.NONE;
        assert !zero.emergencyUsed;
        assert zero.decide(first, 8, lethal, site, () -> 99) == HealerMind.Aid.RESCUE;
        assert zero.isDirty() && zero.emergencyUsed;
        assert zero.decide(new HealerMind(), 8, lethal, site, () -> 0) == HealerMind.Aid.NONE;
        var reload = HealerWorld.read(zero.writeNbt(new NbtCompound(), null), null);
        reload.chancePercent = 0;
        assert reload.decide(first, 5000, lethal, site, () -> 0) == HealerMind.Aid.NONE;
        var partial = new HealerWorld();
        partial.chancePercent = 25;
        var other = new HealerMind();
        partial.minds.put(UUID.randomUUID(), other);
        assert partial.decide(other, 4, injury, site, () -> 25) == HealerMind.Aid.NONE;
        var retry = HealerWorld.read(partial.writeNbt(new NbtCompound(), null), null);
        other = retry.minds.values().iterator().next();
        assert partial.decide(other, 8, injury, site, () -> 0) == HealerMind.Aid.NONE;
        assert partial.decide(other, 1204, injury, site, () -> 24) == HealerMind.Aid.PROTECT;
        assert !partial.emergencyUsed;
        partial.departed = true;
        partial.chancePercent = 0;
        assert partial.decide(other, 4000, lethal, site, () -> 0) == HealerMind.Aid.NONE;
        var world = new HealerWorld();
        var id = UUID.randomUUID();
        var mind = new HealerMind();
        mind.lastAid = 650;
        mind.strikes = 2;
        mind.site = new HealerMind.Site("overworld", 1, 2, 3);
        mind.incident = "fire";
        mind.leftDanger = true;
        mind.escalated = true;
        world.minds.put(id, mind);
        world.shadows.put("minecraft:overworld", new net.minecraft.util.math.BlockPos(-37, -41, 231));
        var saved = HealerWorld.read(world.writeNbt(new NbtCompound(), null), null);
        assert saved.shadows.equals(world.shadows);
        assert saved.minds.get(id).lastAid == 650 && saved.minds.get(id).strikes == 2;
        assert saved.minds.get(id).escalated;
        assert saved.minds.get(id).site.equals(mind.site) && saved.minds.get(id).leftDanger;
        assert saved.minds.get(id).incident.equals("fire");
        saved.departed = true;
        assert HealerWorld.read(saved.writeNbt(new NbtCompound(), null), null).departed;
        assert !new HealerWorld().departed;
    }
}
