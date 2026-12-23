package me.whereareiam.intercept.interception.library.packetevents;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.manager.protocol.ProtocolManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.player.HumanoidArm;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.settings.PacketEventsSettings;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientSettings.ChatVisibility;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientSettings.ParticleStatus;
import com.github.retrooper.packetevents.wrapper.configuration.client.WrapperConfigClientSettings;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientSettings;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A player's connection as PacketEvents shows it, without a server: what the player is sent, what their client sends,
 * and what PacketEvents is asked to hand to the server.
 */
public final class TestConnection implements AutoCloseable {
	/**
	 * What PacketEvents is asked to do with packets.
	 */
	@Getter
	private final ProtocolManager packets = mock(ProtocolManager.class);
	/**
	 * Who the connection belongs to.
	 */
	@Getter
	private final User user = mock(User.class);

	/**
	 * Opens the connection of a player who is in the world.
	 *
	 * @param player the player
	 */
	public TestConnection(@NotNull UUID player) {
		PacketEventsAPI<?> api = mock(PacketEventsAPI.class, RETURNS_DEEP_STUBS);
		when(api.getServerManager().getVersion()).thenReturn(ServerVersion.getLatest());
		when(api.getProtocolManager()).thenReturn(packets);
		// Off, unlike in PacketEvents' own plugins, so an event tells whether the listener marked it to be written anew.
		when(api.getSettings()).thenReturn(new PacketEventsSettings().reEncodeByDefault(false));
		PacketEvents.setAPI(api);

		when(user.getUUID()).thenReturn(player);
		when(user.getChannel()).thenReturn(new Object());
		when(user.getConnectionState()).thenReturn(ConnectionState.PLAY);
		when(packets.getUsers()).thenReturn(List.of(user));
	}

	/**
	 * Returns the event of a packet on its way to the player.
	 *
	 * @param packet the packet
	 * @return the event, as PacketEvents gives it to a listener
	 */
	public @NotNull PacketSendEvent sent(@NotNull PacketWrapper<?> packet) {
		return new Sent(user, packet);
	}

	/**
	 * Returns the event of a packet the player's client sent.
	 *
	 * @param packet the packet
	 * @return the event, as PacketEvents gives it to a listener
	 */
	public @NotNull PacketReceiveEvent received(@NotNull PacketWrapper<?> packet) {
		return new Received(user, packet);
	}

	/**
	 * Returns the settings a client sends while the player is in the world.
	 *
	 * @param locale the locale code of its language, such as {@code en_us}
	 * @return the packet
	 */
	public @NotNull WrapperPlayClientSettings settings(@NotNull String locale) {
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

	/**
	 * Returns the settings a client sends before that, while the server configures it.
	 *
	 * @param locale the locale code of its language, such as {@code en_us}
	 * @return the packet
	 */
	public @NotNull WrapperConfigClientSettings configurationSettings(@NotNull String locale) {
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

	@Override
	public void close() {
		PacketEvents.setAPI(null);
	}

	private static final class Sent extends PacketSendEvent {
		private Sent(User user, PacketWrapper<?> packet) {
			super(
					packet.getPacketId(),
					packet.getPacketTypeData().getPacketType(),
					packet.getServerVersion(),
					user.getChannel(),
					user,
					null,
					null
			);
			setLastUsedWrapper(packet);
		}
	}

	private static final class Received extends PacketReceiveEvent {
		private Received(User user, PacketWrapper<?> packet) {
			super(
					packet.getPacketId(),
					packet.getPacketTypeData().getPacketType(),
					packet.getServerVersion(),
					user.getChannel(),
					user,
					null,
					null
			);
			setLastUsedWrapper(packet);
		}
	}
}
