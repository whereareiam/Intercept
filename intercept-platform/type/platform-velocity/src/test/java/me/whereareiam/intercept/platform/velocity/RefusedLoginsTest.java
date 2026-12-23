package me.whereareiam.intercept.platform.velocity;

import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent.PreLoginComponentResult;
import com.velocitypowered.api.proxy.InboundConnection;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import me.whereareiam.intercept.interception.library.AdventureText;
import me.whereareiam.intercept.interception.library.OutgoingMessages;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static me.whereareiam.intercept.interception.Surface.KICK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefusedLoginsTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Component REASON = Component.text("<lang key=ban.griefing>");
	private static final Component ENGLISH = Component.text("Griefing");
	private static final Component GERMAN = Component.text("Zerstörung");

	@Mock
	private ProxyServer proxy;
	@Mock
	private InboundConnection connection;
	@Mock
	private Player alice;
	@Mock
	private OutgoingMessages<Component> messages;

	private RefusedLogins logins;

	@BeforeEach
	void start() {
		lenient().when(alice.getUniqueId()).thenReturn(ALICE);
		lenient().when(messages.language(ALICE)).thenReturn(Locale.GERMAN);
		lenient().when(messages.language(null)).thenReturn(Locale.ENGLISH);

		logins = new RefusedLogins(proxy, new Object(), messages);
	}

	@Test
	void aRefusedPlayerReadsTheReasonInTheirLanguage() {
		when(messages.translate(KICK, REASON, AdventureText.KEYED, Locale.GERMAN)).thenReturn(GERMAN);
		LoginEvent login = new LoginEvent(alice, null);
		login.setResult(ComponentResult.denied(REASON));

		logins.onLogin(login);

		assertEquals(Optional.of(GERMAN), login.getResult().getReasonComponent());
	}

	@Test
	void whoeverIsRefusedBeforeTheyAreVerifiedReadsTheReasonInTheDefaultLanguage() {
		when(messages.translate(KICK, REASON, AdventureText.KEYED, Locale.ENGLISH)).thenReturn(ENGLISH);
		PreLoginEvent login = new PreLoginEvent(connection, "Alice", ALICE);
		login.setResult(PreLoginComponentResult.denied(REASON));

		logins.onPreLogin(login);

		assertEquals(Optional.of(ENGLISH), login.getResult().getReasonComponent());
	}

	@Test
	void aReasonWithNothingToTranslateStaysAsItIs() {
		ComponentResult denied = ComponentResult.denied(REASON);
		LoginEvent login = new LoginEvent(alice, null);
		login.setResult(denied);

		logins.onLogin(login);

		assertSame(denied, login.getResult());
	}

	@Test
	void aLoginNobodyRefusesGoesOnAsItWas() {
		PreLoginComponentResult verified = PreLoginComponentResult.forceOnlineMode();
		PreLoginEvent before = new PreLoginEvent(connection, "Alice", ALICE);
		before.setResult(verified);
		LoginEvent login = new LoginEvent(alice, null);

		logins.onPreLogin(before);
		logins.onLogin(login);

		assertSame(verified, before.getResult());
		assertTrue(login.getResult().isAllowed());
		verifyNoInteractions(messages);
	}
}
