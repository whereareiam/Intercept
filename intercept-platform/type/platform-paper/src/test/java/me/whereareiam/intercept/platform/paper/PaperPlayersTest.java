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

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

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

	@Mock
	private Plugin plugin;
	@Mock
	private Server server;
	@Mock
	private LanguageService languages;
	@Mock
	private AsyncScheduler scheduler;
	@Captor
	private ArgumentCaptor<Consumer<ScheduledTask>> later;

	private PaperPlayers players;

	@BeforeEach
	void start() {
		lenient().when(plugin.getServer()).thenReturn(server);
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
		players.onPreLogin(preLogin(ALICE, connection(), AsyncPlayerPreLoginEvent.Result.KICK_OTHER));

		tellEnded(ALICE);

		verify(languages).load(ALICE);
		verify(languages, never()).unload(ALICE);
	}

	// Bob's connection is closed as well, but they have yet to quit, and other plugins may ask for their choice then.
	@Test
	void theEndOfOneConnectionLeavesAPlayerWhoIsStillInTheWorld() {
		PlayerLoginConnection alice = logIn(ALICE);
		PlayerLoginConnection bob = logIn(BOB);
		when(bob.isConnected()).thenReturn(false);
		when(server.getPlayer(BOB)).thenReturn(mock(Player.class));

		end(alice, ALICE);
		verify(languages).unload(ALICE);
		verify(languages, never()).unload(BOB);

		tellEnded(BOB);
		verify(languages).unload(BOB);
	}

	// Alice left after the read, but before the game verified their login, which Paper tells nobody.
	@Test
	void anEndPaperDoesNotTellIsFoundAtTheNextOne() {
		PlayerLoginConnection alice = logIn(ALICE);
		PlayerLoginConnection bob = logIn(BOB);
		when(alice.isConnected()).thenReturn(false);

		end(bob, BOB);

		verify(languages).unload(ALICE);
		verify(languages).unload(BOB);
	}

	@Test
	void aPlayerWhoLeavesDuringTheReadIsUnloaded() {
		PlayerLoginConnection connection = connection();
		when(connection.isConnected()).thenReturn(false);

		players.onPreLogin(preLogin(ALICE, connection, AsyncPlayerPreLoginEvent.Result.ALLOWED));

		verify(languages).unload(ALICE);
	}

	@Test
	void aChoiceThatCannotBeReadIsUnloadedAllTheSame() {
		PlayerLoginConnection connection = connection();
		doThrow(new IllegalStateException("The database is down")).when(languages).load(ALICE);
		AsyncPlayerPreLoginEvent event = preLogin(ALICE, connection, AsyncPlayerPreLoginEvent.Result.ALLOWED);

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
		when(server.getPluginManager()).thenReturn(mock(PluginManager.class));
		when(server.getAsyncScheduler()).thenReturn(scheduler);
		doReturn(List.of(alice)).when(server).getOnlinePlayers();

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
		players.onPreLogin(preLogin(player, connection, AsyncPlayerPreLoginEvent.Result.ALLOWED));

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

	private static AsyncPlayerPreLoginEvent preLogin(UUID player, PlayerLoginConnection connection, AsyncPlayerPreLoginEvent.Result result) {
		AsyncPlayerPreLoginEvent event = mock(AsyncPlayerPreLoginEvent.class);
		when(event.getLoginResult()).thenReturn(result);
		lenient().when(event.getUniqueId()).thenReturn(player);
		lenient().when(event.getConnection()).thenReturn(connection);

		return event;
	}
}
