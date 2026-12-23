package me.whereareiam.intercept.interception.library.mixin;

import me.whereareiam.intercept.interception.common.outgoing.DefaultOutgoingMessages;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.intercept.language.InMemoryLanguageService;
import me.whereareiam.intercept.message.RecordingMessageService;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PacketTranslationTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Component MARKER = Component.literal("<lang key=welcome>");

	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH, Locale.GERMAN);
	private final PacketTranslation translation = new PacketTranslation(new DefaultOutgoingMessages<>(
			PacketTranslationTest::intercept,
			languages,
			new RecordingMessageService(),
			Logger.getAnonymousLogger()
	));

	@BeforeAll
	static void loadGame() {
		TestGame.load();
	}

	@BeforeEach
	void start() {
		translation.initialize();
	}

	@AfterEach
	void stop() {
		translation.shutdown();
	}

	@Test
	void everyTextIsTranslatedForThePlaceItIsShownIn() {
		Connection alice = connection(new Joining(ALICE));

		assertEquals("en CHAT", sent(alice, new ClientboundSystemChatPacket(MARKER, false)));
		assertEquals("en ACTION_BAR", sent(alice, new ClientboundSystemChatPacket(MARKER, true)));
		assertEquals("en ACTION_BAR", sent(alice, new ClientboundSetActionBarTextPacket(MARKER)));
		assertEquals("en KICK", sent(alice, new ClientboundDisconnectPacket(MARKER)));
		assertEquals("en KICK", sent(alice, new ClientboundLoginDisconnectPacket(MARKER)));
	}

	@Test
	void aPlayerReadsTheLanguageTheySeeAndTheDefaultBeforeTheyAreKnown() {
		Packet<?> packet = new ClientboundDisconnectPacket(MARKER);
		assertEquals("en KICK", sent(connection(new Joining(null)), packet));

		languages.choose(ALICE, Locale.GERMAN);
		assertEquals("de KICK", sent(connection(new Joining(ALICE)), packet));
	}

	@Test
	void aTextWithNothingToTranslateIsSentAsItWas() {
		Packet<?> packet = new ClientboundSystemChatPacket(Component.literal("Alice joined"), false);

		assertSame(packet, PacketTranslation.rewrite(connection(new Joining(ALICE)), packet));
	}

	@Test
	void nothingIsTranslatedForAConnectionWithoutAPlayer() {
		Packet<?> packet = new ClientboundDisconnectPacket(MARKER);

		assertSame(packet, PacketTranslation.rewrite(connection(null), packet));
	}

	@Test
	void nothingIsTranslatedOnceInterceptHasStopped() {
		Packet<?> packet = new ClientboundDisconnectPacket(MARKER);
		translation.shutdown();

		assertSame(packet, PacketTranslation.rewrite(connection(new Joining(ALICE)), packet));
	}

	private static String sent(Connection connection, Packet<?> packet) {
		Component text = switch (PacketTranslation.rewrite(connection, packet)) {
			case ClientboundSystemChatPacket chat -> chat.content();
			case ClientboundSetActionBarTextPacket bar -> bar.text();
			case ClientboundDisconnectPacket kick -> kick.reason();
			case ClientboundLoginDisconnectPacket refusal -> refusal.getReason();
			default -> throw new IllegalArgumentException(packet + " shows no text");
		};

		return text.getString();
	}

	private static Connection connection(@Nullable PacketListener listener) {
		Connection connection = mock(Connection.class);
		when(connection.getPacketListener()).thenReturn(listener);

		return connection;
	}

	// Stands for markers and rules: the marker becomes the language and the place it is translated for.
	private static net.kyori.adventure.text.Component intercept(
			Surface surface,
			net.kyori.adventure.text.Component message,
			Locale language
	) {
		if (!message.equals(net.kyori.adventure.text.Component.text(MARKER.getString()))) return null;

		return net.kyori.adventure.text.Component.text(language.toLanguageTag() + " " + surface);
	}

	/**
	 * A player before they are in the world, as the game's listeners tell of them with Intercept's Mixins.
	 */
	private record Joining(@Nullable UUID intercept$uniqueId) implements PacketListener, JoiningPlayer {
		@Override
		public @NotNull RegistryAccess intercept$registryAccess() {
			return RegistryAccess.EMPTY;
		}

		@Override
		public @NotNull PacketFlow flow() {
			return PacketFlow.SERVERBOUND;
		}

		@Override
		public @NotNull ConnectionProtocol protocol() {
			return ConnectionProtocol.CONFIGURATION;
		}

		@Override
		public void onDisconnect(@NotNull DisconnectionDetails details) {
		}

		@Override
		public boolean isAcceptingMessages() {
			return true;
		}
	}
}
