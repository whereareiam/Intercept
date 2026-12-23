package me.whereareiam.intercept.platform.velocity;

import com.github.retrooper.packetevents.event.PacketListener;
import com.google.inject.Provider;
import com.google.inject.multibindings.Multibinder;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.proxy.ProxyServer;
import me.whereareiam.attache.LibraryManager;
import me.whereareiam.intercept.adapter.command.CommandSource;
import me.whereareiam.intercept.common.translation.AdventureFormat;
import me.whereareiam.intercept.interception.library.packetevents.MessagePacketListener;
import me.whereareiam.intercept.interception.library.packetevents.PacketEventsInterception;
import me.whereareiam.intercept.language.LanguageApplier;
import me.whereareiam.intercept.lifecycle.LibraryLoader;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.platform.AttacheLibraryLoader;
import me.whereareiam.intercept.platform.PlatformConfiguration;
import me.whereareiam.intercept.platform.Slf4jHandler;
import me.whereareiam.intercept.platform.format.AdventureV5Format;
import me.whereareiam.intercept.platform.velocity.command.VelocityCommandManagerProvider;
import org.incendo.cloud.CommandManager;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.nio.file.Path;

/**
 * Velocity's part: the effective locale carries a player's chosen language, so the proxy renders keys in it, and the
 * reason a login is refused with is translated in Velocity's own events. With PacketEvents on the proxy, system messages
 * passing through it are translated as well.
 */
public final class VelocityConfiguration extends PlatformConfiguration {
	private final ProxyServer proxy;
	private final PluginContainer container;
	private final LibraryManager libraries;

	public VelocityConfiguration(
			@NotNull ProxyServer proxy,
			@NotNull PluginContainer container,
			@NotNull Logger logger,
			@NotNull Path dataPath,
			@NotNull LibraryManager libraries
	) {
		super(dataPath, Slf4jHandler.logger(logger));
		this.proxy = proxy;
		this.container = container;
		this.libraries = libraries;
	}

	@Override
	protected void configurePlatform() {
		bind(ProxyServer.class).toInstance(proxy);
		bind(PluginContainer.class).toInstance(container);
		bind(LibraryManager.class).toInstance(libraries);

		Multibinder<RuntimeLifecycle> lifecycles = Multibinder.newSetBinder(binder(), RuntimeLifecycle.class);
		lifecycles.addBinding().to(VelocityPlayers.class);
		lifecycles.addBinding().to(RefusedLogins.class);
		if (!proxy.getPluginManager().isLoaded("packetevents")) return;

		lifecycles.addBinding().to(PacketEventsInterception.class);
		Multibinder.newSetBinder(binder(), PacketListener.class).addBinding().to(MessagePacketListener.class);
	}

	@Override
	protected @NotNull Class<? extends LibraryLoader> libraryLoader() {
		return AttacheLibraryLoader.class;
	}

	@Override
	protected @NotNull Class<? extends AdventureFormat> adventureFormat() {
		return AdventureV5Format.class;
	}

	@Override
	protected @NotNull Class<? extends LanguageApplier> languageApplier() {
		return EffectiveLocaleApplier.class;
	}

	@Override
	protected @NotNull Class<? extends Provider<CommandManager<CommandSource>>> commandManager() {
		return VelocityCommandManagerProvider.class;
	}
}
