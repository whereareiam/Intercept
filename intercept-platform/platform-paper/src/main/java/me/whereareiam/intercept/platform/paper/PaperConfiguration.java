package me.whereareiam.intercept.platform.paper;

import com.github.retrooper.packetevents.event.PacketListener;
import com.google.inject.Provider;
import com.google.inject.multibindings.Multibinder;
import me.whereareiam.attache.LibraryManager;
import me.whereareiam.intercept.adapter.command.CommandSource;
import me.whereareiam.intercept.common.translation.AdventureFormat;
import me.whereareiam.intercept.integration.placeholderapi.PlaceholderApiConfiguration;
import me.whereareiam.intercept.interception.library.packetevents.MessagePacketListener;
import me.whereareiam.intercept.interception.library.packetevents.PacketEventsInterception;
import me.whereareiam.intercept.language.LanguageApplier;
import me.whereareiam.intercept.lifecycle.LibraryLoader;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.platform.AttacheLibraryLoader;
import me.whereareiam.intercept.platform.PlatformConfiguration;
import me.whereareiam.intercept.platform.format.AdventureV5Format;
import me.whereareiam.intercept.platform.paper.command.PaperCommandManagerProvider;
import org.bukkit.plugin.Plugin;
import org.incendo.cloud.CommandManager;
import org.jetbrains.annotations.NotNull;

/**
 * Paper's part: system messages are translated in the packets, and the client's settings tell the server each player's
 * chosen language in place of their client's, so Paper renders keys in it. PlaceholderAPI gets Intercept's placeholders
 * when the server runs it.
 */
public final class PaperConfiguration extends PlatformConfiguration {
	private final Plugin plugin;
	private final LibraryManager libraries;

	public PaperConfiguration(@NotNull Plugin plugin, @NotNull LibraryManager libraries) {
		super(plugin.getDataFolder().toPath(), plugin.getLogger());
		this.plugin = plugin;
		this.libraries = libraries;
	}

	@Override
	protected void configurePlatform() {
		bind(Plugin.class).toInstance(plugin);
		bind(LibraryManager.class).toInstance(libraries);

		Multibinder<RuntimeLifecycle> lifecycles = Multibinder.newSetBinder(binder(), RuntimeLifecycle.class);
		lifecycles.addBinding().to(PacketEventsInterception.class);
		lifecycles.addBinding().to(PaperPlayers.class);

		Multibinder<PacketListener> listeners = Multibinder.newSetBinder(binder(), PacketListener.class);
		listeners.addBinding().to(ClientLocales.class);
		listeners.addBinding().to(MessagePacketListener.class);
		listeners.addBinding().to(RefusedLogins.class);

		if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) install(new PlaceholderApiConfiguration());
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
		return ClientLocales.class;
	}

	@Override
	protected @NotNull Class<? extends Provider<CommandManager<CommandSource>>> commandManager() {
		return PaperCommandManagerProvider.class;
	}
}
