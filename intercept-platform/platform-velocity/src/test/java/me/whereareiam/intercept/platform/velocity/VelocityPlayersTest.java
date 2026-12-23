package me.whereareiam.intercept.platform.velocity;

import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.DisconnectEvent.LoginStatus;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.PlayerSettingsChangedEvent;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.player.PlayerSettings;
import me.whereareiam.intercept.language.InMemoryLanguageService;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VelocityPlayersTest {
	private static final UUID ALICE = UUID.randomUUID();

	@Mock
	private ProxyServer proxy;
	@Mock
	private PluginContainer container;

	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH);

	private VelocityPlayers players;

	@BeforeEach
	void start() {
		players = new VelocityPlayers(proxy, container, languages);
	}

	@Test
	void theLanguageOfAClientIsReported() {
		Player alice = alice();
		PlayerSettings settings = mock(PlayerSettings.class);
		when(settings.getLocale()).thenReturn(Locale.GERMANY);
		logIn(alice);

		players.onSettingsChanged(new PlayerSettingsChangedEvent(alice, settings));

		assertEquals(Locale.GERMANY, languages.effective(ALICE));
	}

	@Test
	void aChoiceIsUnloadedOnceItsConnectionHasEnded() {
		Player alice = alice();
		logIn(alice);
		assertLoaded(ALICE);

		players.onDisconnect(new DisconnectEvent(alice, LoginStatus.SUCCESSFUL_LOGIN));
		players.onDisconnect(new DisconnectEvent(alice, LoginStatus.SUCCESSFUL_LOGIN));

		assertLoaded();
	}

	@Test
	void theEndOfAnOldConnectionLeavesTheNewOne() {
		Player old = alice();
		Player current = alice();
		logIn(old);
		logIn(current);

		players.onDisconnect(new DisconnectEvent(old, LoginStatus.CONFLICTING_LOGIN));
		assertLoaded(ALICE);

		players.onDisconnect(new DisconnectEvent(current, LoginStatus.SUCCESSFUL_LOGIN));
		assertLoaded();
	}

	@Test
	void theEndOfARefusedLoginLeavesThePlayerWhoIsOn() {
		logIn(alice());
		Player refused = alice();
		LoginEvent login = new LoginEvent(refused, null);
		login.setResult(ComponentResult.denied(Component.text("Not now")));

		players.onLogin(login);
		assertLoaded(ALICE, ALICE);

		players.onDisconnect(new DisconnectEvent(refused, LoginStatus.CANCELLED_BY_PROXY));
		assertLoaded(ALICE);
	}

	// Velocity refuses some logins itself, before it asks the plugins.
	@Test
	void theEndOfALoginThatNeverGotThatFarLeavesThePlayerWhoIsOn() {
		logIn(alice());

		players.onDisconnect(new DisconnectEvent(alice(), LoginStatus.CONFLICTING_LOGIN));

		assertLoaded(ALICE);
	}

	// Velocity tells the end of such a connection twice: when it ends, and once the login is through.
	@Test
	void aPlayerWhoLeavesDuringTheReadIsUnloadedAfterIt() {
		Player alice = alice();
		languages.duringNextLoad(() -> {
			players.onDisconnect(new DisconnectEvent(alice, LoginStatus.CANCELLED_BY_USER));
			assertLoaded(ALICE);
		});

		logIn(alice);
		players.onDisconnect(new DisconnectEvent(alice, LoginStatus.CANCELLED_BY_USER_BEFORE_COMPLETE));

		assertLoaded();
	}

	@Test
	void aChoiceThatCannotBeReadIsUnloadedAllTheSame() {
		Player alice = alice();
		languages.duringNextLoad(() -> {
			throw new IllegalStateException("The database is down");
		});

		assertThrows(IllegalStateException.class, () -> logIn(alice));
		assertLoaded(ALICE);

		players.onDisconnect(new DisconnectEvent(alice, LoginStatus.SUCCESSFUL_LOGIN));
		assertLoaded();
	}

	private void logIn(Player player) {
		players.onLogin(new LoginEvent(player, null));
	}

	// A player is here once for each connection their languages are loaded for.
	private void assertLoaded(UUID... players) {
		assertEquals(List.of(players), languages.getLoaded());
	}

	private static Player alice() {
		Player player = mock(Player.class);
		lenient().when(player.getUniqueId()).thenReturn(ALICE);

		return player;
	}
}
