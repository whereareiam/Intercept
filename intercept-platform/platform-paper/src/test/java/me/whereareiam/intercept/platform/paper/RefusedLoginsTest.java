package me.whereareiam.intercept.platform.paper;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.event.UserDisconnectEvent;
import com.github.retrooper.packetevents.protocol.player.User;
import io.papermc.paper.connection.PlayerLoginConnection;
import me.whereareiam.intercept.interception.common.outgoing.DefaultOutgoingMessages;
import me.whereareiam.intercept.language.InMemoryLanguageService;
import me.whereareiam.intercept.message.RecordingMessageService;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * How a login's end is learned from PacketEvents. That the reason is translated in the packet is for the live scenarios.
 */
@ExtendWith(MockitoExtension.class)
class RefusedLoginsTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Object CHANNEL = new Object();
	private static final SocketAddress FROM_HOME = new InetSocketAddress(InetAddress.getLoopbackAddress(), 50001);

	@Mock(answer = Answers.RETURNS_DEEP_STUBS)
	private PacketEventsAPI<Object> packetEvents;
	@Mock
	private Plugin plugin;
	@Mock
	private PlayerLoginConnection connection;
	@Mock
	private User user;

	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH);

	private RefusedLogins logins;

	@BeforeEach
	void start() {
		PacketEvents.setAPI(packetEvents);
		lenient().when(packetEvents.getNettyManager().getChannelOperator().remoteAddress(CHANNEL)).thenReturn(FROM_HOME);
		lenient().when(user.getChannel()).thenReturn(CHANNEL);
		lenient().when(connection.getAddress()).thenReturn(FROM_HOME);

		PaperPlayers players = new PaperPlayers(plugin, languages);
		logins = new RefusedLogins(new DefaultOutgoingMessages<>(
				(surface, message, language) -> null,
				languages,
				new RecordingMessageService(),
				Logger.getAnonymousLogger()
		), players);
		logIn(players);
	}

	@AfterEach
	void stop() {
		PacketEvents.setAPI(null);
	}

	@Test
	void aLoginThatEndsBeforeItSucceedsIsForgotten() {
		logins.onUserDisconnect(new UserDisconnectEvent(user));

		assertEquals(List.of(), languages.getLoaded());
	}

	// PacketEvents tells it as soon as the connection is closed, when the player has yet to quit.
	@Test
	void theEndOfAPlayerWhoCameInIsLeftToPaper() {
		when(user.getUUID()).thenReturn(ALICE);

		logins.onUserDisconnect(new UserDisconnectEvent(user));

		assertEquals(List.of(ALICE), languages.getLoaded());
	}

	// Leaves the connection closed, as it is when PacketEvents tells of its end.
	private void logIn(PaperPlayers players) {
		AsyncPlayerPreLoginEvent event = mock(AsyncPlayerPreLoginEvent.class);
		when(event.getUniqueId()).thenReturn(ALICE);
		when(event.getConnection()).thenReturn(connection);
		when(connection.isConnected()).thenReturn(true);
		players.onPreLogin(event);

		lenient().when(connection.isConnected()).thenReturn(false);
	}
}
