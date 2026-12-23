package me.whereareiam.intercept.platform.velocity;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.player.PlayerSettingsChangedEvent;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads a player's languages while they log in, so even the reason of a refused login can be translated, sets the chosen
 * one as their effective locale once they are in, takes the one their client reports, and forgets them when their
 * connection has ended.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class VelocityPlayers implements RuntimeLifecycle {
	private static final short AFTER_OTHER_PLUGINS = Short.MIN_VALUE + 1;

	private final @NotNull ProxyServer proxy;
	private final @NotNull PluginContainer container;
	private final @NotNull LanguageService languages;
	// The connections languages were loaded for. Velocity tells the end of logins it refused before that as well.
	private final Set<Player> loaded = ConcurrentHashMap.newKeySet();

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.CONNECTIONS;
	}

	@Override
	public void initialize() {
		proxy.getEventManager().register(container, this);
	}

	@Override
	public void shutdown() {
		proxy.getEventManager().unregisterListener(container, this);
	}

	@Subscribe(priority = AFTER_OTHER_PLUGINS)
	public void onLogin(@NotNull LoginEvent event) {
		try {
			languages.load(event.getPlayer().getUniqueId());
		} finally {
			loaded.add(event.getPlayer());
		}
	}

	@Subscribe
	public void onPostLogin(@NotNull PostLoginEvent event) {
		languages.chosen(event.getPlayer().getUniqueId()).ifPresent(event.getPlayer()::setEffectiveLocale);
	}

	// Handled at once, so the first message after the client's settings is in its language already.
	@Subscribe(async = false)
	public void onSettingsChanged(@NotNull PlayerSettingsChangedEvent event) {
		languages.report(event.getPlayer().getUniqueId(), event.getPlayerSettings().getLocale());
	}

	@Subscribe(priority = AFTER_OTHER_PLUGINS)
	public void onDisconnect(@NotNull DisconnectEvent event) {
		if (loaded.remove(event.getPlayer())) languages.unload(event.getPlayer().getUniqueId());
	}
}
