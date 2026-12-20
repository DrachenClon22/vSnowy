
package vsnowy;

import org.slf4j.Logger;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;

@Plugin(
    id = "vsnowy",
    name = "vSnowy",
    version = "1.0.0",
    description = "Christmas mood velocity plugin",
    authors = {"DrachenClon22"}
)
public class VelocityTemplate {

    private final Logger logger;

    @Inject
    public VelocityTemplate(Logger logger) {
        this.logger = logger;
    }

    @Subscribe
    public void onProxyInitialization(
            ProxyInitializeEvent event
    ) {
        logger.info("vSnowy has been enabled!");
    }
}
