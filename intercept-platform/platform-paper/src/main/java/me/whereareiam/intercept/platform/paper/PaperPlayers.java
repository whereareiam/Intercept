package me.whereareiam.intercept.platform.paper;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import io.papermc.paper.connection.PlayerConnection;
import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.SocketAddress;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads a player's languages while they log in, so the client settings they send next are already rewritten and the
 * reason of a refused login can be translated, and forgets them when their connection has ended.
 *
 * <p>Paper tells whose connection has ended, but not which one, so the connections are asked themselves: the one a
 * player logs in through stays the same until they leave. It tells the end of a login only when the game had begun to
 * verify it, which is not certain for one a plugin refused. {@link RefusedLogins} learns of those from the packets.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PaperPlayers implements Listener, RuntimeLifecycle {
	private final @NotNull Plugin plugin;
	private final @NotNull LanguageService languages;
	// The connections languages were loaded for, and the player of each.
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

	/**
	 * Returns who logs in or plays through a connection that is known by its address alone, as in a packet.
	 *
	 * @param address the connection's own address, not one a proxy forwards
	 * @return the player, or {@code null} when their login has not come far enough or players share the address, as those
	 * of a proxy on the same machine can
	 */
	@Nullable UUID player(@NotNull SocketAddress address) {
		List<UUID> players = loaded.entrySet().stream()
				.filter(known -> known.getKey().getAddress().equals(address))
				.map(Map.Entry::getValue)
				.distinct()
				.toList();

		return players.size() == 1 ? players.getFirst() : null;
	}

	/**
	 * Forgets the player of a login that came to nothing, once its connection is closed.
	 *
	 * @param address the connection's own address
	 */
	void loginEnded(@NotNull SocketAddress address) {
		loaded.forEach((connection, player) -> {
			if (connection.getAddress().equals(address)) unloadIfEnded(connection, player);
		});
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onPreLogin(@NotNull AsyncPlayerPreLoginEvent event) {
		load(event.getConnection(), event.getUniqueId());
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onClose(@NotNull PlayerConnectionCloseEvent event) {
		UUID ended = event.getPlayerUniqueId();
		loaded.forEach((connection, player) -> {
			if (player.equals(ended)) unloadIfEnded(connection, player);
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
