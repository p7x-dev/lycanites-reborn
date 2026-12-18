package com.lycanitesreborn.fabric;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

final class HealerWorld extends PersistentState {
    private static final Type<HealerWorld> TYPE = new Type<>(HealerWorld::new, HealerWorld::read, null);
    final Map<UUID, HealerMind> minds = new HashMap<>();
    final Map<String, BlockPos> shadows = new HashMap<>();
    boolean departed, emergencyUsed;
    int chancePercent = 100;

    boolean inactive() {
        return departed || (chancePercent == 0 && emergencyUsed);
    }

    HealerMind.Aid decide(HealerMind mind, long now, HealerMind.Danger danger,
                          HealerMind.Site site, java.util.function.IntSupplier roll) {
        if (inactive()) return HealerMind.Aid.NONE;
        long before = mind.retryAfter;
        var aid = mind.assess(now, danger, site, chancePercent, roll);
        if (chancePercent == 0 && aid == HealerMind.Aid.RESCUE) {
            emergencyUsed = true;
            markDirty();
        }
        if (before != mind.retryAfter) markDirty();
        return aid;
    }

    static HealerWorld get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, "lycanitesreborn_dark_healer");
    }

    static HealerWorld read(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        var state = new HealerWorld();
        state.emergencyUsed = tag.getBoolean("EmergencyUsed");
        state.departed = tag.getBoolean("Departed");
        var anchors = tag.getCompound("Shadows");
        for (String id : anchors.getKeys()) state.shadows.put(id, BlockPos.fromLong(anchors.getLong(id)));
        var players = tag.getCompound("Players");
        for (String id : players.getKeys()) {
            var data = players.getCompound(id);
            var mind = new HealerMind();
            mind.retryAfter = data.getLong("RetryAfter");
            mind.lastAid = data.getLong("Aid");
            mind.incident = data.getString("Incident");
            mind.leftDanger = data.getBoolean("Away");
            if (data.contains("Dimension")) mind.site = new HealerMind.Site(data.getString("Dimension"),
                data.getInt("X"), data.getInt("Y"), data.getInt("Z"));
            mind.strikes = data.getInt("Strikes");
            mind.recovered = data.getBoolean("Recovered");
            mind.escalated = data.getBoolean("Escalated");
            state.minds.put(UUID.fromString(id), mind);
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        tag.putBoolean("EmergencyUsed", emergencyUsed);
        tag.putBoolean("Departed", departed);
        var anchors = new NbtCompound();
        shadows.forEach((dimension, pos) -> anchors.putLong(dimension, pos.asLong()));
        tag.put("Shadows", anchors);
        var players = new NbtCompound();
        minds.forEach((id, mind) -> {
            if (mind.lastAid < 0 && mind.retryAfter == 0) return;
            var data = new NbtCompound();
            data.putLong("RetryAfter", mind.retryAfter);
            data.putLong("Aid", mind.lastAid);
            data.putString("Incident", mind.incident);
            data.putBoolean("Away", mind.leftDanger);
            if (mind.site != null) {
                data.putString("Dimension", mind.site.dimension());
                data.putInt("X", mind.site.x());
                data.putInt("Y", mind.site.y());
                data.putInt("Z", mind.site.z());
            }
            data.putInt("Strikes", mind.strikes);
            data.putBoolean("Recovered", mind.recovered);
            data.putBoolean("Escalated", mind.escalated);
            players.put(id.toString(), data);
        });
        tag.put("Players", players);
        return tag;
    }
}
