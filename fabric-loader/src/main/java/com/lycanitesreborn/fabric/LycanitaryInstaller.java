package com.lycanitesreborn.fabric;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import net.fabricmc.loader.api.FabricLoader;

/** Installs the bundled optional shader pack once, without fetching anything from the network. */
final class LycanitaryInstaller {
    private static final String RESOURCE = "/assets/lycanitesreborn/shaders/lycanitary.zip";
    private static final String FILE_NAME = "Lycanitary-Lycanites-Reborn.zip";

    static void installIfIrisIsPresent() {
        var loader = FabricLoader.getInstance();
        if (!loader.isModLoaded("iris")) return;

        Path shaderpacks = loader.getGameDir().resolve("shaderpacks");
        Path target = shaderpacks.resolve(FILE_NAME);
        Path temporary = shaderpacks.resolve(FILE_NAME + ".tmp");
        try (var input = LycanitaryInstaller.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                LycanitesFabric.LOGGER.warn("Bundled Lycanitary shader pack is missing from the mod JAR");
                return;
            }
            byte[] bundled = input.readAllBytes();
            if (Files.exists(target) && Arrays.equals(Files.readAllBytes(target), bundled)) return;
            Files.createDirectories(shaderpacks);
            Files.write(temporary, bundled);
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            LycanitesFabric.LOGGER.info("Installed optional Lycanitary shader pack to {}", target);
        } catch (IOException error) {
            LycanitesFabric.LOGGER.warn("Could not install optional Lycanitary shader pack", error);
            try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
        }
    }

    private LycanitaryInstaller() { }
}
