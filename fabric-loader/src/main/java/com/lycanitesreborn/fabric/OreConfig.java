package com.lycanitesreborn.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Per-save-independent switches for registering ore generation in biome source data. */
final class OreConfig {
    static boolean shadow = true;
    static boolean ember = true;
    static boolean end = true;

    static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("lycanites-reborn/ores.json");
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, "{\n  \"shadowOreEnabled\": true,\n  \"emberOreEnabled\": true,\n  \"endOreEnabled\": true\n}\n");
            }
            JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            shadow = bool(json, "shadowOreEnabled");
            ember = bool(json, "emberOreEnabled");
            end = bool(json, "endOreEnabled");
        } catch (IOException | RuntimeException error) {
            LycanitesFabric.LOGGER.error("Could not load ore generation config, enabling all ores", error);
        }
    }

    private static boolean bool(JsonObject json, String key) {
        return !json.has(key) || json.get(key).getAsBoolean();
    }
}
