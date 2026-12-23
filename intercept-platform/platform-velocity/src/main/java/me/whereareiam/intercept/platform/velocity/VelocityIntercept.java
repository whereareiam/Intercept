package me.whereareiam.intercept.platform.velocity;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import me.whereareiam.attache.platform.velocity.VelocityLibraryManager;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.nio.file.Path;

/**
 * Intercept on Velocity. Libraries load first, so this class only names Attache and Velocity's own types; Intercept
 * itself starts in {@link VelocityRuntime}. Velocity's own Guice builds this class, so it is injected through
 * {@code jakarta.inject}, which Intercept's relocated Guice leaves alone. {@code velocity-plugin.json} declares it.
 */
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class VelocityIntercept {
	private final @NotNull ProxyServer proxy;
	private final @NotNull PluginContainer container;
	private final @NotNull Logger logger;
	private final @DataDirectory @NotNull Path dataPath;
	private VelocityRuntime runtime;

	@Subscribe
	public void onInitialize(@NotNull ProxyInitializeEvent event) {
		VelocityLibraryManager libraries = new VelocityLibraryManager(proxy, container, logger, dataPath, ".libraries");
		libraries.loadDescriptors();

		runtime = new VelocityRuntime(proxy, container, logger, dataPath, libraries);
		runtime.start();
	}

	@Subscribe
	public void onShutdown(@NotNull ProxyShutdownEvent event) {
		if (runtime != null) runtime.stop();
		runtime = null;
	}
}
