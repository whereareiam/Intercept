package me.whereareiam.intercept.platform.neoforge;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import me.whereareiam.semantica.format.adventure.MinecraftLocales;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ClientInformation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ClientInformationUpdatedEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Reads a player's languages while they log in, so everything they are sent afterwards can be translated, takes the one
 * their client reports, and forgets them when their connection has ended.
 *
 * <p>NeoForge has an event only for a client that changes its language in the world, so the Mixins ask and tell this
 * class the rest. The game verifies a login on every tick of the server; it goes on with it once the languages are read,
 * which happens on a thread of its own. The game's own limit of 30 seconds for a login stays in force.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class NeoForgePlayers implements RuntimeLifecycle {
	private static volatile @Nullable NeoForgePlayers active;

	private final @NotNull LanguageService languages;
	private final @Named("intercept") @NotNull Logger logger;
	private ExecutorService readers;
	private LanguageReads<Connection> reads;

	/**
	 * Tells whether the game may go on with a login; called by the Mixin on every tick the game verifies it.
	 *
	 * @param connection the connection the player logs in through
	 * @param uniqueId   the player
	 * @return whether the player's languages are read, or Intercept is not running
	 */
	public static boolean isReady(@NotNull Connection connection, @NotNull UUID uniqueId) {
		NeoForgePlayers current = active;
		return current == null || current.reads.isRead(connection, uniqueId);
	}

	/**
	 * Takes the language of a client the game configures; called by the Mixin when the client has told it.
	 *
	 * @param uniqueId the player
	 * @param client   what the client told of itself
	 */
	public static void configured(@NotNull UUID uniqueId, @NotNull ClientInformation client) {
		NeoForgePlayers current = active;
		if (current != null) current.report(uniqueId, client);
	}

	/**
	 * Forgets the player of a connection that has ended; called by the Mixin once for every connection.
	 *
	 * @param connection the connection
	 */
	public static void ended(@NotNull Connection connection) {
		NeoForgePlayers current = active;
		if (current != null) current.reads.end(connection);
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
		reads = new LanguageReads<>(languages, readers, logger);
		active = this;
		NeoForge.EVENT_BUS.register(this);
	}

	@Override
	public void shutdown() {
		NeoForge.EVENT_BUS.unregister(this);
		active = null;
		if (readers != null) readers.shutdownNow();
	}

	@SubscribeEvent
	public void onClientInformation(@NotNull ClientInformationUpdatedEvent event) {
		report(event.getEntity().getUUID(), event.getUpdatedInformation());
	}

	private void report(UUID uniqueId, ClientInformation client) {
		languages.report(uniqueId, MinecraftLocales.toLocale(client.language()));
	}
}
