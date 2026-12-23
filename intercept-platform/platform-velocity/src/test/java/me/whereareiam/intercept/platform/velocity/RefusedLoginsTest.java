package me.whereareiam.intercept.platform.velocity;

import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent.PreLoginComponentResult;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.proxy.InboundConnection;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import me.whereareiam.intercept.interception.common.outgoing.DefaultOutgoingMessages;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.intercept.language.InMemoryLanguageService;
import me.whereareiam.intercept.message.RecordingMessageService;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.TranslationStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class RefusedLoginsTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Component MARKER = Component.text("<lang key=ban.griefing>");

	@Mock
	private ProxyServer proxy;
	@Mock
	private PluginContainer container;
	@Mock
	private InboundConnection connection;
	@Mock
	private Player alice;

	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH, Locale.GERMAN);
	private final TranslationStore.StringBased<MessageFormat> texts = TranslationStore.messageFormat(Key.key("intercept", "test"));

	private RefusedLogins logins;

	@BeforeEach
	void start() {
		lenient().when(alice.getUniqueId()).thenReturn(ALICE);
		languages.choose(ALICE, Locale.GERMAN);
		texts.register("ban.griefing", Locale.GERMAN, new MessageFormat("Zerstörung"));
		GlobalTranslator.translator().addSource(texts);

		logins = new RefusedLogins(proxy, container, new DefaultOutgoingMessages<>(
				RefusedLoginsTest::intercept,
				languages,
				new RecordingMessageService(),
				Logger.getAnonymousLogger()
		));
	}

	@AfterEach
	void stop() {
		GlobalTranslator.translator().removeSource(texts);
	}

	@Test
	void aRefusedPlayerReadsTheReasonInTheirLanguage() {
		assertEquals(Component.text("[de ban.griefing]"), refused(MARKER));
	}

	@Test
	void aReasonThatIsAKeyIsRenderedInTheirLanguage() {
		assertEquals(Component.text("Zerstörung"), refused(Component.translatable("ban.griefing")));
	}

	@Test
	void whoeverIsRefusedBeforeTheyAreVerifiedReadsTheReasonInTheDefaultLanguage() {
		PreLoginEvent login = new PreLoginEvent(connection, "Alice", ALICE);
		login.setResult(PreLoginComponentResult.denied(MARKER));

		logins.onPreLogin(login);

		assertEquals(Optional.of(Component.text("[en ban.griefing]")), login.getResult().getReasonComponent());
	}

	@Test
	void aReasonWithNothingToTranslateStaysAsItIs() {
		ComponentResult denied = ComponentResult.denied(Component.text("Not now"));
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
	}

	private Component refused(Component reason) {
		LoginEvent login = new LoginEvent(alice, null);
		login.setResult(ComponentResult.denied(reason));

		logins.onLogin(login);

		return login.getResult().getReasonComponent().orElseThrow();
	}

	// Stands for markers and rules, which only the kick surface has here.
	private static Component intercept(Surface surface, Component message, Locale language) {
		if (surface != Surface.KICK || !message.equals(MARKER)) return null;

		return Component.text("[" + language.toLanguageTag() + " ban.griefing]");
	}
}
