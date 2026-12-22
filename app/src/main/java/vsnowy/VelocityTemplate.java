
package vsnowy;

import java.nio.file.Path;

import org.slf4j.Logger;

import com.google.inject.Inject;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;

import com.github.retrooper.packetevents.PacketEvents;
import io.github.retrooper.packetevents.velocity.factory.VelocityPacketEventsBuilder;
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

        PacketEvents.setAPI(
            VelocityPacketEventsBuilder.build(
                server,
                pluginContainer,
                logger,
                dataDirectory
            )
        );

        PacketEvents.getAPI().load();

        PacketEvents.getAPI().getEventManager().registerListener(new WinterPacketListener());

        PacketEvents.getAPI().init();

        logger.info("vSnowy initialized!");
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        PacketEvents.getAPI().terminate();

        logger.info("vSnowy disabled!");
    }
}
