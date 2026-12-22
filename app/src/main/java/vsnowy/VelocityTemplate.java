
package vsnowy;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;

import org.slf4j.Logger;

import com.github.retrooper.packetevents.PacketEvents;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;

import io.github.retrooper.packetevents.velocity.factory.VelocityPacketEventsBuilder;
import vsnowy.command.SnowCommand;
import vsnowy.config.WinterConfig;
import vsnowy.packet.WeatherPacketHandler;
import vsnowy.packet.WinterPacketListener;

@Plugin(
    id = "vsnowy",
    name = "vSnowy",
    version = "1.0.0",
    description = "Christmas mood velocity plugin",
    authors = {"DrachenClon22"}
)
public class VelocityTemplate {

    private final ProxyServer server;
    private final Logger logger;
    private final PluginContainer pluginContainer;
    private final Path dataDirectory;

    private WeatherPacketHandler weatherPacketHandler;
    private WinterConfig winterConfig;

    @Inject
    public VelocityTemplate(
            ProxyServer server,
            Logger logger,
            PluginContainer pluginContainer,
            @DataDirectory Path dataDirectory
    ) {
        this.server = server;
        this.logger = logger;
        this.pluginContainer = pluginContainer;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        try {
            this.winterConfig = WinterConfig.load(dataDirectory);
        } catch (IOException e) {
            logger.error("Failed to load vSnowy configuration", e);
            throw new RuntimeException(e);
        }

        try {
            this.weatherPacketHandler = new WeatherPacketHandler(dataDirectory);
        } catch (SQLException e) {
            logger.error("Failed to initialize WeatherPacketHandler", e);
            throw new RuntimeException(e);
        }

        PacketEvents.setAPI(
            VelocityPacketEventsBuilder.build(
                server,
                pluginContainer,
                logger,
                dataDirectory
            )
        );

        PacketEvents.getAPI().load();

        PacketEvents.getAPI().getEventManager().registerListener(
            new WinterPacketListener(server, pluginContainer, weatherPacketHandler, winterConfig)
        );

        PacketEvents.getAPI().init();

        CommandManager commandManager = server.getCommandManager();
        CommandMeta meta = commandManager.metaBuilder("snow")
            //.aliases("sneg")
            .plugin(this)
            .build();

        commandManager.register(meta, new SnowCommand(server, weatherPacketHandler).createCommand());

        logger.info("vSnowy initialized!");
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        try {
            weatherPacketHandler.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        PacketEvents.getAPI().terminate();

        logger.info("vSnowy disabled!");
    }
}
