package vsnowy.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

public final class WinterConfig {

    private static final String ENABLED_SERVERS = "enabled-servers";
    private static final String ENABLED_IN_LIMBO = "enabled-in-limbo";

    private final Set<String> enabledServers;
    private final boolean enabledInLimbo;

    private WinterConfig(Set<String> enabledServers, boolean enabledInLimbo) {
        this.enabledServers = enabledServers;
        this.enabledInLimbo = enabledInLimbo;
    }

    public static WinterConfig load(Path dataDirectory) throws IOException {
        Files.createDirectories(dataDirectory);
        Path configFile = dataDirectory.resolve("config.yml");

        if (Files.notExists(configFile)) {
            Properties defaults = new Properties();
            defaults.setProperty(ENABLED_SERVERS, "");
            defaults.setProperty(ENABLED_IN_LIMBO, "false");
            try (OutputStream output = Files.newOutputStream(configFile)) {
                defaults.store(output, "vSnowy settings; an empty enabled-servers value enables snow on all servers");
            }
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(configFile)) {
            properties.load(input);
        }

        String enabledInLimboValue = properties.getProperty(ENABLED_IN_LIMBO, "false").trim();
        if (!enabledInLimboValue.equalsIgnoreCase("true")
                && !enabledInLimboValue.equalsIgnoreCase("false")) {
            throw new IOException("Invalid " + ENABLED_IN_LIMBO + " value in " + configFile);
        }

        Set<String> enabledServers = Arrays.stream(properties.getProperty(ENABLED_SERVERS, "").split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .map(name -> name.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());

        return new WinterConfig(enabledServers, Boolean.parseBoolean(enabledInLimboValue));
    }

    public boolean isEnabledOn(Optional<String> serverName) {
        if (serverName.isEmpty()) {
            return enabledInLimbo;
        }
        return enabledServers.isEmpty()
                || enabledServers.contains(serverName.get().toLowerCase(Locale.ROOT));
    }
}
