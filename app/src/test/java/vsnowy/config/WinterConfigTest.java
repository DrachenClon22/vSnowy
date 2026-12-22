package vsnowy.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WinterConfigTest {

    @Test
    void defaultsToAllServersButNotLimbo(@TempDir Path dataDirectory) throws IOException {
        WinterConfig config = WinterConfig.load(dataDirectory);

        assertTrue(config.isEnabledOn(Optional.of("survival")));
        assertFalse(config.isEnabledOn(Optional.empty()));
    }

    @Test
    void respectsConfiguredServersAndLimboSetting(@TempDir Path dataDirectory) throws IOException {
        Files.createDirectories(dataDirectory);
        Files.writeString(dataDirectory.resolve("config.yml"),
                "enabled-servers=survival, creative\n"
                        + "enabled-in-limbo=true\n");

        WinterConfig config = WinterConfig.load(dataDirectory);

        assertTrue(config.isEnabledOn(Optional.of("SURVIVAL")));
        assertTrue(config.isEnabledOn(Optional.of("creative")));
        assertFalse(config.isEnabledOn(Optional.of("lobby")));
        assertTrue(config.isEnabledOn(Optional.empty()));
    }
}
