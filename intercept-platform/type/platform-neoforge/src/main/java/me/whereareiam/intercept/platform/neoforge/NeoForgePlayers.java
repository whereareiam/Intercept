package me.whereareiam.intercept.platform.neoforge;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.StartupPhase;
import net.minecraft.network.Connection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Reads a player's chosen language while they log in, so everything they are sent afterwards can be in it, and forgets
 * it when their connection has ended.
 *
 * <p>NeoForge has no event for either, so the Mixins ask and tell this class. The game verifies a login on every tick
 * of the server; it goes on with it once the choice is read, which happens on a thread of its own. The game's own
 * limit of 30 seconds for a login stays in force.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class NeoForgePlayers implements RuntimeLifecycle {
	private static volatile @Nullable LanguageReads<Connection> active;

	private final @NotNull LanguageService languages;
	private final @Named("intercept") @NotNull Logger logger;
	private ExecutorService readers;

	/**
	 * Tells whether the game may go on with a login; called by the Mixin on every tick the game verifies it.
	 *
	 * @param connection the connection the player logs in through
	 * @param uniqueId   the player
	 * @return whether the player's choice is read, or Intercept is not running
	 */
	public static boolean isReady(@NotNull Connection connection, @NotNull UUID uniqueId) {
		LanguageReads<Connection> current = active;
		return current == null || current.isRead(connection, uniqueId);
	}

	/**
	 * Forgets the player of a connection that has ended; called by the Mixin once for every connection.
	 *
	 * @param connection the connection
	 */
	public static void ended(@NotNull Connection connection) {
		LanguageReads<Connection> current = active;
		if (current != null) current.end(connection);
	}

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.CONNECTIONS;
	}

	// Every read has a thread of its own, so a slow one only holds up the login it belongs to.
	@Override
	public void initialize() {
		readers = Executors.newCachedThreadPool(Thread.ofPlatform()
				.daemon()
				.name("Intercept language reader ", 0)
				.factory());
		active = new LanguageReads<>(languages, readers, logger);
	}

	@Override
	public void shutdown() {
		active = null;
		if (readers != null) readers.shutdownNow();
	}
}
