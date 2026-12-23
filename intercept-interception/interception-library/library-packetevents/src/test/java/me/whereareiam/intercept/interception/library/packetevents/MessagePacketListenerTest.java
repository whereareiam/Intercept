package me.whereareiam.intercept.interception.library.packetevents;

import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.configuration.server.WrapperConfigServerDisconnect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerActionBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisconnect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSystemChatMessage;
import me.whereareiam.intercept.interception.common.outgoing.DefaultOutgoingMessages;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.intercept.language.InMemoryLanguageService;
import me.whereareiam.intercept.message.RecordingMessageService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagePacketListenerTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Component MARKER = Component.text("<lang key=welcome>");

	private final TestConnection connection = new TestConnection(ALICE);
	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH, Locale.GERMAN);
	private final MessagePacketListener listener = new MessagePacketListener(new DefaultOutgoingMessages<>(
			MessagePacketListenerTest::intercept,
			languages,
			new RecordingMessageService(),
			Logger.getAnonymousLogger()
	));

	@AfterEach
	void close() {
		connection.close();
	}

	@Test
	void everyTextIsTranslatedForThePlaceItIsShownIn() {
		assertEquals("en CHAT", sent(new WrapperPlayServerSystemChatMessage(false, MARKER)));
		assertEquals("en ACTION_BAR", sent(new WrapperPlayServerSystemChatMessage(true, MARKER)));
		assertEquals("en ACTION_BAR", sent(new WrapperPlayServerActionBar(MARKER)));
		assertEquals("en KICK", sent(new WrapperPlayServerDisconnect(MARKER)));
		assertEquals("en KICK", sent(new WrapperConfigServerDisconnect(MARKER)));
	}

	@Test
	void aTextWithNothingToTranslateIsSentAsItWas() {
		WrapperPlayServerActionBar packet = new WrapperPlayServerActionBar(Component.text("3 seconds left"));
		PacketSendEvent event = connection.sent(packet);

		listener.onPacketSend(event);

		assertFalse(event.needsReEncode());
	}

	@Test
	void aPlayerReadsTheLanguageTheySee() {
		languages.choose(ALICE, Locale.GERMAN);

		assertEquals("de KICK", sent(new WrapperPlayServerDisconnect(MARKER)));
	}

	private String sent(PacketWrapper<?> packet) {
		PacketSendEvent event = connection.sent(packet);
		listener.onPacketSend(event);
		assertTrue(event.needsReEncode());

		Component text = switch (event.getLastUsedWrapper()) {
			case WrapperPlayServerSystemChatMessage message -> message.getMessage();
			case WrapperPlayServerActionBar bar -> bar.getActionBarText();
			case WrapperPlayServerDisconnect kick -> kick.getReason();
			case WrapperConfigServerDisconnect kick -> kick.getReason();
			default -> throw new IllegalArgumentException(packet + " shows no text");
		};

		return ((TextComponent) text).content();
	}

	// Stands for markers and rules: the marker becomes the language and the place it is translated for.
	private static Component intercept(Surface surface, Component message, Locale language) {
		return message.equals(MARKER) ? Component.text(language.toLanguageTag() + " " + surface) : null;
	}
}
