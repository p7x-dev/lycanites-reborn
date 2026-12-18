package com.lycanitesreborn.fabric;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class HealerConfig {
    static int load(Path file) throws IOException {
        if (Files.notExists(file)) {
            Files.createDirectories(file.getParent());
            Files.writeString(file, "{\n  \"chancePercent\": 100\n}\n");
        }
        var value = JsonParser.parseString(Files.readString(file)).getAsJsonObject().get("chancePercent");
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber())
            throw new IllegalArgumentException("Expected numeric chancePercent");
        int chance = value.getAsBigDecimal().intValueExact();
        if (chance < 0 || chance > 100) throw new IllegalArgumentException("chancePercent outside 0..100");
        return chance;
    }
}
