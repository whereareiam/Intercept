package me.whereareiam.intercept.platform.paper;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.UserDisconnectEvent;
import com.github.retrooper.packetevents.manager.protocol.ProtocolManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.player.HumanoidArm;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.settings.PacketEventsSettings;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientSettings;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientSettings.ChatVisibility;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientSettings.ParticleStatus;
import com.github.retrooper.packetevents.wrapper.configuration.client.WrapperConfigClientSettings;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientSettings;
import me.whereareiam.intercept.language.LanguageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientLocalesTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Object CHANNEL = new Object();

	@Mock(answer = Answers.RETURNS_DEEP_STUBS)
	private PacketEventsAPI<Object> packetEvents;
	@Mock
	private ProtocolManager packets;
	@Mock
	private LanguageService languages;
	@Mock
	private User alice;

	private ClientLocales locales;

	// PacketEvents would write every packet anew; without that, an event tells whether the listener asked for it.
	@BeforeEach
	void start() {
		lenient().when(packetEvents.getServerManager().getVersion()).thenReturn(ServerVersion.getLatest());
		lenient().when(packetEvents.getSettings()).thenReturn(new PacketEventsSettings().reEncodeByDefault(false));
		lenient().when(packetEvents.getProtocolManager()).thenReturn(packets);
		lenient().when(packets.getUsers()).thenReturn(List.of(alice));
		PacketEvents.setAPI(packetEvents);

		lenient().when(alice.getUUID()).thenReturn(ALICE);
		lenient().when(alice.getChannel()).thenReturn(CHANNEL);
		lenient().when(alice.getConnectionState()).thenReturn(ConnectionState.PLAY);
		lenient().when(languages.chosen(ALICE)).thenReturn(Optional.empty());

		locales = new ClientLocales(() -> languages);
	}

	@AfterEach
	void stop() {
		PacketEvents.setAPI(null);
	}

	@Test
	void theServerIsToldTheClientsLanguageWhenThePlayerChoseNone() {
		assertFalse(receive(configuring("de_de")).needsReEncode());
		assertFalse(receive(playing("fr_fr")).needsReEncode());

		verify(languages).report(ALICE, Locale.GERMANY);
		verify(languages).report(ALICE, Locale.FRANCE);
	}

	@Test
	void theServerIsToldTheChosenLanguageInPlaceOfTheClients() {
		when(languages.chosen(ALICE)).thenReturn(Optional.of(Locale.GERMAN));

		assertToldGerman(configuring("en_us"));
		assertToldGerman(playing("fr_fr"));

		verify(languages).report(ALICE, Locale.US);
		verify(languages).report(ALICE, Locale.FRANCE);
	}

	@Test
	void theServerIsToldANewChoiceWithTheSettingsTheClientSentLast() {
		WrapperPlayClientSettings settings = receivePlaying("en_us");

		locales.apply(ALICE, Locale.GERMAN);

		assertEquals("de", settings.getLocale());
		verify(packets).receivePacketSilently(CHANNEL, settings);
	}

	@Test
	void aPlayerWhoResetsTheirChoiceIsSeenWithTheLanguageOfTheirClientAgain() {
		when(languages.chosen(ALICE)).thenReturn(Optional.of(Locale.GERMAN));
		WrapperPlayClientSettings settings = receivePlaying("fr_fr");
		assertEquals("de", settings.getLocale());

		locales.apply(ALICE, null);

		assertEquals("fr_fr", settings.getLocale());
	}

	@Test
	void aChoiceWaitsForTheSettingsWhileThePlayerIsNotInTheWorldYet() {
		receive(configuring("en_us"));

		locales.apply(ALICE, Locale.GERMAN);

		assertNothingReplayed();
	}

	@Test
	void aPlayerWhoLeftIsForgotten() {
		receivePlaying("en_us");
		locales.onUserDisconnect(new UserDisconnectEvent(alice));

		locales.apply(ALICE, Locale.GERMAN);

		assertNothingReplayed();
	}

	private void assertToldGerman(WrapperCommonClientSettings<?> sent) {
		PacketReceiveEvent event = receive(sent);

		assertTrue(event.needsReEncode());
		assertEquals("de", ((WrapperCommonClientSettings<?>) event.getLastUsedWrapper()).getLocale());
	}

	private void assertNothingReplayed() {
		verify(packets, never()).receivePacketSilently(any(), any(WrapperPlayClientSettings.class));
	}

	private WrapperPlayClientSettings receivePlaying(String locale) {
		return (WrapperPlayClientSettings) receive(playing(locale)).getLastUsedWrapper();
	}

	private PacketReceiveEvent receive(WrapperCommonClientSettings<?> settings) {
		PacketReceiveEvent event = new Received(alice, settings);
		locales.onPacketReceive(event);

		return event;
	}

	private static WrapperPlayClientSettings playing(String locale) {
		return new WrapperPlayClientSettings(
				locale,
				12,
				ChatVisibility.FULL,
				true,
				(byte) 0,
				HumanoidArm.RIGHT,
				false,
				true,
				ParticleStatus.ALL
		);
	}

	private static WrapperConfigClientSettings configuring(String locale) {
		return new WrapperConfigClientSettings(
				locale,
				12,
				ChatVisibility.FULL,
				true,
				(byte) 0,
				HumanoidArm.RIGHT,
				false,
				true,
				ParticleStatus.ALL
		);
	}

	/**
	 * A packet the client sent, which PacketEvents has read already.
	 */
	private static final class Received extends PacketReceiveEvent {
		private Received(User user, WrapperCommonClientSettings<?> settings) {
			super(
					settings.getPacketId(),
					settings.getPacketTypeData().getPacketType(),
					settings.getServerVersion(),
					CHANNEL,
					user,
					null,
					null
			);
			setLastUsedWrapper(settings);
		}
	}
}
