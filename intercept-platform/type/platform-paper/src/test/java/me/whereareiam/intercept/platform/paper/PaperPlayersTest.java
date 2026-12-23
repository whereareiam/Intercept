package me.whereareiam.intercept.platform.paper;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import io.papermc.paper.connection.PlayerConnection;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.connection.PlayerLoginConnection;
import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.whereareiam.intercept.language.LanguageService;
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
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
	private LanguageService languages;
	@Mock
	private AsyncScheduler scheduler;
	@Captor
	private ArgumentCaptor<Consumer<ScheduledTask>> later;

	private PaperPlayers players;

	@BeforeEach
	void start() {
		players = new PaperPlayers(plugin, languages);
	}

	@Test
	void aChoiceIsUnloadedOnceItsConnectionHasEnded() {
		PlayerLoginConnection connection = logIn(ALICE);
		verify(languages).load(ALICE);

		end(connection, ALICE);
		tellEnded(ALICE);

		verify(languages).unload(ALICE);
	}

	@Test
	void theEndOfAnOldConnectionLeavesTheNewOne() {
		PlayerLoginConnection old = logIn(ALICE);
		PlayerLoginConnection current = logIn(ALICE);

		end(old, ALICE);
		verify(languages).unload(ALICE);

		end(current, ALICE);
		verify(languages, times(2)).unload(ALICE);
	}

	@Test
	void theEndOfARefusedLoginLeavesThePlayerWhoIsOn() {
		logIn(ALICE);
		PlayerLoginConnection refused = refuse(ALICE, FROM_HOME);

		end(refused, ALICE);

		verify(languages, times(2)).load(ALICE);
		verify(languages).unload(ALICE);
	}

	// The packets tell the end at once. Paper can tell it as well, when the game had begun to verify the login.
	@Test
	void aRefusedLoginIsUnloadedOnceItsAddressIsLeft() {
		PlayerLoginConnection refused = refuse(ALICE, FROM_HOME);
		verify(languages).load(ALICE);

		players.loginEnded(FROM_HOME);
		verify(languages, never()).unload(ALICE);

		when(refused.isConnected()).thenReturn(false);
		players.loginEnded(FROM_WORK);
		verify(languages, never()).unload(ALICE);

		players.loginEnded(FROM_HOME);
		tellEnded(ALICE);
		verify(languages).unload(ALICE);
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
		verify(languages).unload(ALICE);
		verify(languages, never()).unload(BOB);

		tellEnded(BOB);
		verify(languages).unload(BOB);
	}

	@Test
	void aPlayerWhoLeavesDuringTheReadIsUnloaded() {
		PlayerLoginConnection connection = connection();
		when(connection.isConnected()).thenReturn(false);

		players.onPreLogin(preLogin(ALICE, connection));

		verify(languages).unload(ALICE);
	}

	@Test
	void aChoiceThatCannotBeReadIsUnloadedAllTheSame() {
		PlayerLoginConnection connection = connection();
		doThrow(new IllegalStateException("The database is down")).when(languages).load(ALICE);
		AsyncPlayerPreLoginEvent event = preLogin(ALICE, connection);

		assertThrows(IllegalStateException.class, () -> players.onPreLogin(event));
		end(connection, ALICE);

		verify(languages).unload(ALICE);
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
		verifyNoInteractions(languages);

		later.getValue().accept(mock(ScheduledTask.class));
		verify(languages).load(ALICE);
		verify(languages, never()).unload(ALICE);

		end(connection, ALICE);
		verify(languages).unload(ALICE);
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
