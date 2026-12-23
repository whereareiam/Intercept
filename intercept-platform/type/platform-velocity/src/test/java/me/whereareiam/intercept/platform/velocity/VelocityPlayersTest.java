package me.whereareiam.intercept.platform.velocity;

import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.DisconnectEvent.LoginStatus;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.PlayerSettingsChangedEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.player.PlayerSettings;
import me.whereareiam.intercept.language.LanguageService;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VelocityPlayersTest {
	private static final UUID ALICE = UUID.randomUUID();

	@Mock
	private ProxyServer proxy;
	@Mock
	private LanguageService languages;

	private VelocityPlayers players;

	@BeforeEach
	void start() {
		players = new VelocityPlayers(proxy, new Object(), languages);
	}

	@Test
	void theLanguageOfAClientIsReported() {
		PlayerSettings settings = mock(PlayerSettings.class);
		when(settings.getLocale()).thenReturn(Locale.GERMANY);

		players.onSettingsChanged(new PlayerSettingsChangedEvent(alice(), settings));

		verify(languages).report(ALICE, Locale.GERMANY);
	}

	@Test
	void aChoiceIsUnloadedOnceItsConnectionHasEnded() {
		Player alice = alice();
		players.onLogin(new LoginEvent(alice));
		verify(languages).load(ALICE);

		players.onDisconnect(new DisconnectEvent(alice, LoginStatus.SUCCESSFUL_LOGIN));
		players.onDisconnect(new DisconnectEvent(alice, LoginStatus.SUCCESSFUL_LOGIN));

		verify(languages).unload(ALICE);
	}

	@Test
	void theEndOfAnOldConnectionLeavesTheNewOne() {
		Player old = alice();
		Player current = alice();
		players.onLogin(new LoginEvent(old));
		players.onLogin(new LoginEvent(current));

		players.onDisconnect(new DisconnectEvent(old, LoginStatus.CONFLICTING_LOGIN));
		verify(languages).unload(ALICE);

		players.onDisconnect(new DisconnectEvent(current, LoginStatus.SUCCESSFUL_LOGIN));
		verify(languages, times(2)).unload(ALICE);
	}

	@Test
	void theEndOfARefusedLoginLeavesThePlayerWhoIsOn() {
		players.onLogin(new LoginEvent(alice()));
		Player refused = alice();
		LoginEvent login = new LoginEvent(refused);
		login.setResult(ComponentResult.denied(Component.text("Not now")));

		players.onLogin(login);
		players.onDisconnect(new DisconnectEvent(refused, LoginStatus.CANCELLED_BY_PROXY));

		verify(languages, times(2)).load(ALICE);
		verify(languages).unload(ALICE);
	}

	// Velocity refuses some logins itself, before it asks the plugins.
	@Test
	void theEndOfALoginThatNeverGotThatFarLeavesThePlayerWhoIsOn() {
		players.onLogin(new LoginEvent(alice()));

		players.onDisconnect(new DisconnectEvent(alice(), LoginStatus.CONFLICTING_LOGIN));

		verify(languages, never()).unload(ALICE);
	}

	// Velocity tells the end of such a connection twice: when it ends, and once the login is through.
	@Test
	void aPlayerWhoLeavesDuringTheReadIsUnloadedAfterIt() {
		Player alice = alice();
		doAnswer(read -> {
			players.onDisconnect(new DisconnectEvent(alice, LoginStatus.CANCELLED_BY_USER));
			verify(languages, never()).unload(ALICE);
			return null;
		}).when(languages).load(ALICE);

		players.onLogin(new LoginEvent(alice));
		players.onDisconnect(new DisconnectEvent(alice, LoginStatus.CANCELLED_BY_USER_BEFORE_COMPLETE));

		verify(languages).unload(ALICE);
	}

	@Test
	void aChoiceThatCannotBeReadIsUnloadedAllTheSame() {
		Player alice = alice();
		doThrow(new IllegalStateException("The database is down")).when(languages).load(ALICE);

		assertThrows(IllegalStateException.class, () -> players.onLogin(new LoginEvent(alice)));
		players.onDisconnect(new DisconnectEvent(alice, LoginStatus.SUCCESSFUL_LOGIN));

		verify(languages).unload(ALICE);
	}

	private static Player alice() {
		Player player = mock(Player.class);
		lenient().when(player.getUniqueId()).thenReturn(ALICE);

		return player;
	}
}
