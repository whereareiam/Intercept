package me.whereareiam.intercept.platform.paper;

import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.UserDisconnectEvent;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientSettings;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientSettings;
import me.whereareiam.intercept.interception.library.packetevents.TestConnection;
import me.whereareiam.intercept.language.InMemoryLanguageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ClientLocalesTest {
	private static final UUID ALICE = UUID.randomUUID();

	private final TestConnection connection = new TestConnection(ALICE);
	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH, Locale.GERMAN);
	private final ClientLocales locales = new ClientLocales(() -> languages);

	@BeforeEach
	void logIn() {
		languages.load(ALICE);
	}

	@AfterEach
	void close() {
		connection.close();
	}

	@Test
	void theServerIsToldTheClientsLanguageWhenThePlayerChoseNone() {
		assertFalse(receive(connection.configurationSettings("de_de")).needsReEncode());
		assertEquals(Locale.GERMANY, languages.effective(ALICE));

		assertFalse(receive(connection.settings("fr_fr")).needsReEncode());
		assertEquals(Locale.FRANCE, languages.effective(ALICE));
	}

	@Test
	void theServerIsToldTheChosenLanguageInPlaceOfTheClients() {
		languages.choose(ALICE, Locale.GERMAN);

		assertToldGerman(connection.configurationSettings("en_us"));
		assertToldGerman(connection.settings("fr_fr"));

		languages.reset(ALICE);
		assertEquals(Locale.FRANCE, languages.effective(ALICE));
	}

	@Test
	void theServerIsToldANewChoiceWithTheSettingsTheClientSentLast() {
		WrapperPlayClientSettings settings = receivePlaying("en_us");

		locales.apply(ALICE, Locale.GERMAN);

		assertEquals("de", settings.getLocale());
		verify(connection.getPackets()).receivePacketSilently(connection.getUser().getChannel(), settings);
	}

	@Test
	void aPlayerWhoResetsTheirChoiceIsSeenWithTheLanguageOfTheirClientAgain() {
		languages.choose(ALICE, Locale.GERMAN);
		WrapperPlayClientSettings settings = receivePlaying("fr_fr");
		assertEquals("de", settings.getLocale());

		locales.apply(ALICE, null);

		assertEquals("fr_fr", settings.getLocale());
	}

	@Test
	void aChoiceWaitsForTheSettingsWhileThePlayerIsNotInTheWorldYet() {
		receive(connection.configurationSettings("en_us"));

		locales.apply(ALICE, Locale.GERMAN);

		assertNothingReplayed();
	}

	@Test
	void aPlayerWhoLeftIsForgotten() {
		receivePlaying("en_us");
		locales.onUserDisconnect(new UserDisconnectEvent(connection.getUser()));

		locales.apply(ALICE, Locale.GERMAN);

		assertNothingReplayed();
	}

	private void assertToldGerman(WrapperCommonClientSettings<?> sent) {
		PacketReceiveEvent event = receive(sent);

		assertTrue(event.needsReEncode());
		assertEquals("de", ((WrapperCommonClientSettings<?>) event.getLastUsedWrapper()).getLocale());
	}

	private void assertNothingReplayed() {
		verify(connection.getPackets(), never()).receivePacketSilently(any(), any(WrapperPlayClientSettings.class));
	}

	private WrapperPlayClientSettings receivePlaying(String locale) {
		return (WrapperPlayClientSettings) receive(connection.settings(locale)).getLastUsedWrapper();
	}

	private PacketReceiveEvent receive(WrapperCommonClientSettings<?> settings) {
		PacketReceiveEvent event = connection.received(settings);
		locales.onPacketReceive(event);

		return event;
	}
}
