package com.lycanitesreborn.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.io.IOException;
import java.nio.file.Files;

/** Population and spawn-point options for generated dungeons. */
final class DungeonConfig {
    private static boolean lycanitesEnabled = true;
    private static boolean bindToRoomSpawnPoints = true;
    private static int overworldMobs = 4, overworldLycanites = 2;
    private static int underwaterMobs = 4, underwaterLycanites = 2;
    private static int netherMobs = 4, netherLycanites = 2;
    private static int endMobs = 4, endLycanites = 2;
    private static int ancientCityMobs = 3, ancientCityLycanites = 1;
    private static int krakenMobs = 4, krakenLycanites = 2;

    private static final int[][] SPAWN_POINTS = {
        {-4, -4}, {4, -4}, {-4, 4}, {4, 4},
        {-3, -1}, {3, -1}, {-3, 1}, {3, 1}
    };

    private DungeonConfig() {}

    static void load() {
        var file = FabricLoader.getInstance().getConfigDir().resolve("lycanites-reborn/dungeons.json");
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, """
                    {
                      "lycanitesSpawningEnabled": true,
                      "bindToRoomSpawnPoints": true,
                      "overworld": { "mobsPerRoom": 4, "lycanitesPerRoom": 2 },
                      "underwater": { "mobsPerRoom": 4, "lycanitesPerRoom": 2 },
                      "nether": { "mobsPerRoom": 4, "lycanitesPerRoom": 2 },
                      "end": { "mobsPerRoom": 4, "lycanitesPerRoom": 2 },
                      "ancientCity": { "mobsPerFloor": 3, "lycanitesPerFloor": 1 },
                      "kraken": { "mobsPerRoom": 4, "lycanitesPerRoom": 2 }
                    }
                    """);
            }
            JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            lycanitesEnabled = bool(json, "lycanitesSpawningEnabled", true);
            bindToRoomSpawnPoints = bool(json, "bindToRoomSpawnPoints", true);
            overworldMobs = count(json, "overworld", "mobsPerRoom", 4);
            overworldLycanites = count(json, "overworld", "lycanitesPerRoom", 2);
            underwaterMobs = count(json, "underwater", "mobsPerRoom", 4);
            underwaterLycanites = count(json, "underwater", "lycanitesPerRoom", 2);
            netherMobs = count(json, "nether", "mobsPerRoom", 4);
            netherLycanites = count(json, "nether", "lycanitesPerRoom", 2);
            endMobs = count(json, "end", "mobsPerRoom", 4);
            endLycanites = count(json, "end", "lycanitesPerRoom", 2);
            ancientCityMobs = count(json, "ancientCity", "mobsPerFloor", 3);
            ancientCityLycanites = count(json, "ancientCity", "lycanitesPerFloor", 1);
            krakenMobs = count(json, "kraken", "mobsPerRoom", 4);
            krakenLycanites = count(json, "kraken", "lycanitesPerRoom", 2);
        } catch (IOException | RuntimeException error) {
            LycanitesFabric.LOGGER.error("Could not load dungeon population config, using defaults", error);
        }
    }

    static int mobsPerRoom(World world, boolean underwater) {
        if (underwater) return underwaterMobs;
        if (world.getRegistryKey() == World.NETHER) return netherMobs;
        if (world.getRegistryKey() == World.END) return endMobs;
        return overworldMobs;
    }

    static int lycanitesPerRoom(World world, boolean underwater) {
        if (!lycanitesEnabled) return 0;
        if (underwater) return underwaterLycanites;
        if (world.getRegistryKey() == World.NETHER) return netherLycanites;
        if (world.getRegistryKey() == World.END) return endLycanites;
        return overworldLycanites;
    }

    static int ancientCityMobs() { return ancientCityMobs; }
    static int ancientCityLycanites() { return lycanitesEnabled ? ancientCityLycanites : 0; }
    static int krakenMobs() { return krakenMobs; }
    static int krakenLycanites() { return lycanitesEnabled ? krakenLycanites : 0; }
    static boolean bindToRoomSpawnPoints() { return bindToRoomSpawnPoints; }

    static BlockPos spawnPoint(Random random, BlockPos center, int slot) {
        if (!bindToRoomSpawnPoints) return center.add(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
        int[] point = SPAWN_POINTS[Math.floorMod(slot, SPAWN_POINTS.length)];
        return center.add(point[0], 0, point[1]);
    }

    private static int count(JsonObject json, String section, String key, int fallback) {
        if (!json.has(section) || !json.get(section).isJsonObject()) return fallback;
        JsonObject values = json.getAsJsonObject(section);
        if (!values.has(key) || !values.get(key).isJsonPrimitive() || !values.getAsJsonPrimitive(key).isNumber()) return fallback;
        return Math.clamp(values.get(key).getAsInt(), 0, 8);
    }

    private static boolean bool(JsonObject json, String key, boolean fallback) {
        if (!json.has(key) || !json.get(key).isJsonPrimitive() || !json.getAsJsonPrimitive(key).isBoolean()) return fallback;
        return json.get(key).getAsBoolean();
    }
}
