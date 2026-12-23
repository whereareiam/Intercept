package me.whereareiam.intercept.platform.paper;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import io.papermc.paper.connection.PlayerConnection;
import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.StartupPhase;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads a player's chosen language before they join, so the client settings they send next are already rewritten,
 * and forgets it when their connection has ended.
 *
 * <p>Paper tells whose connection has ended, but not which one. It also tells it for refused logins, and not at all
 * when a player leaves before the game verifies their login, which comes after the read. So the connections are asked
 * themselves: the one a player logs in through stays the same until they leave.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PaperPlayers implements Listener, RuntimeLifecycle {
	private final @NotNull Plugin plugin;
	private final @NotNull LanguageService languages;
	// The connections a choice was loaded for, and the player of each.
	private final Map<PlayerConnection, UUID> loaded = new ConcurrentHashMap<>();

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.CONNECTIONS;
	}

	// After a reload of the server's plugins, players are on before Intercept is.
	@Override
	public void initialize() {
		plugin.getServer().getPluginManager().registerEvents(this, plugin);

		AsyncScheduler scheduler = plugin.getServer().getAsyncScheduler();
		for (Player player : plugin.getServer().getOnlinePlayers())
			scheduler.runNow(plugin, task -> load(player.getConnection(), player.getUniqueId()));
	}

	@Override
	public void shutdown() {
		HandlerList.unregisterAll(this);
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onPreLogin(AsyncPlayerPreLoginEvent event) {
		if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
		load(event.getConnection(), event.getUniqueId());
	}

	// An end Paper does not tell is found at the next one it tells. Whoever is still in the world has an end of their own
	// to come, and other plugins may ask for their choice when they quit.
	@EventHandler(priority = EventPriority.MONITOR)
	public void onClose(PlayerConnectionCloseEvent event) {
		UUID ended = event.getPlayerUniqueId();
		loaded.forEach((connection, player) -> {
			if (player.equals(ended) || plugin.getServer().getPlayer(player) == null) unloadIfEnded(connection, player);
		});
	}

	private void load(PlayerConnection connection, UUID uniqueId) {
		try {
			languages.load(uniqueId);
		} finally {
			loaded.put(connection, uniqueId);
			unloadIfEnded(connection, uniqueId);
		}
	}

	private void unloadIfEnded(PlayerConnection connection, UUID uniqueId) {
		if (connection.isConnected()) return;
		if (loaded.remove(connection, uniqueId)) languages.unload(uniqueId);
	}
}
