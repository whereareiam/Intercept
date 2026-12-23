package me.whereareiam.intercept.platform.paper;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import io.papermc.paper.connection.PlayerConnection;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.connection.PlayerLoginConnection;
import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.whereareiam.intercept.language.InMemoryLanguageService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaperPlayersTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final UUID BOB = UUID.randomUUID();
	private static final SocketAddress FROM_HOME = new InetSocketAddress(InetAddress.getLoopbackAddress(), 50001);
	private static final SocketAddress FROM_WORK = new InetSocketAddress(InetAddress.getLoopbackAddress(), 50002);

	@Mock
	private Plugin plugin;
	@Mock
	private AsyncScheduler scheduler;
	@Captor
	private ArgumentCaptor<Consumer<ScheduledTask>> later;

	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH);

	private PaperPlayers players;

	@BeforeEach
	void start() {
		players = new PaperPlayers(plugin, languages);
	}

	@Test
	void aChoiceIsUnloadedOnceItsConnectionHasEnded() {
		PlayerLoginConnection connection = logIn(ALICE);
		assertLoaded(ALICE);

		end(connection, ALICE);
		tellEnded(ALICE);

		assertLoaded();
	}

	@Test
	void theEndOfAnOldConnectionLeavesTheNewOne() {
		PlayerLoginConnection old = logIn(ALICE);
		PlayerLoginConnection current = logIn(ALICE);

		end(old, ALICE);
		assertLoaded(ALICE);

		end(current, ALICE);
		assertLoaded();
	}

	@Test
	void theEndOfARefusedLoginLeavesThePlayerWhoIsOn() {
		logIn(ALICE);
		PlayerLoginConnection refused = refuse(ALICE, FROM_HOME);
		assertLoaded(ALICE, ALICE);

		end(refused, ALICE);

		assertLoaded(ALICE);
	}

	// The packets tell the end at once. Paper can tell it as well, when the game had begun to verify the login.
	@Test
	void aRefusedLoginIsUnloadedOnceItsAddressIsLeft() {
		PlayerLoginConnection refused = refuse(ALICE, FROM_HOME);
		players.loginEnded(FROM_HOME);
		assertLoaded(ALICE);

		when(refused.isConnected()).thenReturn(false);
		players.loginEnded(FROM_WORK);
		assertLoaded(ALICE);

		players.loginEnded(FROM_HOME);
		tellEnded(ALICE);
		assertLoaded();
	}

	@Test
	void aPlayerIsFoundByTheAddressOfTheirConnectionUntilItHasEnded() {
		PlayerLoginConnection alice = refuse(ALICE, FROM_HOME);
		refuse(BOB, FROM_WORK);

		assertEquals(ALICE, players.player(FROM_HOME));
		assertEquals(BOB, players.player(FROM_WORK));

		end(alice, ALICE);
		assertNull(players.player(FROM_HOME));
	}

	@Test
	void playersWhoShareAnAddressAreNotTakenForEachOther() {
		refuse(ALICE, FROM_HOME);
		refuse(ALICE, FROM_HOME);
		assertEquals(ALICE, players.player(FROM_HOME));

		refuse(BOB, FROM_HOME);
		assertNull(players.player(FROM_HOME));
	}

	// Bob's connection is closed as well, but they have yet to quit, and other plugins may ask for their choice then.
	@Test
	void theEndOfOneConnectionLeavesAPlayerWhoIsStillInTheWorld() {
		PlayerLoginConnection alice = logIn(ALICE);
		PlayerLoginConnection bob = logIn(BOB);
		when(bob.isConnected()).thenReturn(false);

		end(alice, ALICE);
		assertLoaded(BOB);

		tellEnded(BOB);
		assertLoaded();
	}

	@Test
	void aPlayerWhoLeavesDuringTheReadIsUnloaded() {
		PlayerLoginConnection connection = connection();
		when(connection.isConnected()).thenReturn(false);

		players.onPreLogin(preLogin(ALICE, connection));

		assertLoaded();
	}

	@Test
	void aChoiceThatCannotBeReadIsUnloadedAllTheSame() {
		PlayerLoginConnection connection = connection();
		AsyncPlayerPreLoginEvent event = preLogin(ALICE, connection);
		languages.duringNextLoad(() -> {
			throw new IllegalStateException("The database is down");
		});

		assertThrows(IllegalStateException.class, () -> players.onPreLogin(event));
		assertLoaded(ALICE);

		end(connection, ALICE);
		assertLoaded();
	}

	@Test
	void aPlayerWhoIsOnBeforeInterceptIsLoadedLikeTheOthers() {
		PlayerGameConnection connection = mock(PlayerGameConnection.class);
		when(connection.isConnected()).thenReturn(true);
		Player alice = mock(Player.class);
		when(alice.getUniqueId()).thenReturn(ALICE);
		when(alice.getConnection()).thenReturn(connection);
		Server server = mock(Server.class);
		when(server.getPluginManager()).thenReturn(mock(PluginManager.class));
		when(server.getAsyncScheduler()).thenReturn(scheduler);
		doReturn(List.of(alice)).when(server).getOnlinePlayers();
		when(plugin.getServer()).thenReturn(server);

		players.initialize();
		verify(scheduler).runNow(eq(plugin), later.capture());
		assertLoaded();

		later.getValue().accept(mock(ScheduledTask.class));
		assertLoaded(ALICE);

		end(connection, ALICE);
		assertLoaded();
	}

	// A player is here once for each connection their choice is loaded for.
	private void assertLoaded(UUID... players) {
		assertEquals(List.of(players), languages.getLoaded());
	}

	private PlayerLoginConnection logIn(UUID player) {
		PlayerLoginConnection connection = connection();
		players.onPreLogin(preLogin(player, connection));

		return connection;
	}

	// The choice is read whether or not a plugin refused the login, so the event is not even asked.
	private PlayerLoginConnection refuse(UUID player, SocketAddress address) {
		PlayerLoginConnection connection = connection();
		lenient().when(connection.getAddress()).thenReturn(address);
		players.onPreLogin(preLogin(player, connection));

		return connection;
	}

	private void end(PlayerConnection connection, UUID player) {
		when(connection.isConnected()).thenReturn(false);
		tellEnded(player);
	}

	private void tellEnded(UUID player) {
		PlayerConnectionCloseEvent event = mock(PlayerConnectionCloseEvent.class);
		when(event.getPlayerUniqueId()).thenReturn(player);

		players.onClose(event);
	}

	private static PlayerLoginConnection connection() {
		PlayerLoginConnection connection = mock(PlayerLoginConnection.class);
		lenient().when(connection.isConnected()).thenReturn(true);

		return connection;
	}

	private static AsyncPlayerPreLoginEvent preLogin(UUID player, PlayerLoginConnection connection) {
		AsyncPlayerPreLoginEvent event = mock(AsyncPlayerPreLoginEvent.class);
		when(event.getUniqueId()).thenReturn(player);
		when(event.getConnection()).thenReturn(connection);

		return event;
	}
}
