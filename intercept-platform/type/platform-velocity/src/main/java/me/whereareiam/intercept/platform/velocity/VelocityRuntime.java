package me.whereareiam.intercept.platform.velocity;

import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.proxy.ProxyServer;
import me.whereareiam.attache.LibraryManager;
import me.whereareiam.intercept.platform.PlatformRuntime;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.nio.file.Path;

/**
 * Intercept while the proxy runs, built once its libraries are loaded. {@link VelocityIntercept} only names this class:
 * Velocity verifies the plugin's class before that, and {@link VelocityConfiguration} is a class of Intercept's own
 * Guice.
 */
final class VelocityRuntime extends PlatformRuntime {
	VelocityRuntime(
			@NotNull ProxyServer proxy,
			@NotNull PluginContainer container,
			@NotNull Logger logger,
			@NotNull Path dataPath,
			@NotNull LibraryManager libraries
	) {
		super(new VelocityConfiguration(proxy, container, logger, dataPath, libraries));
	}
}
