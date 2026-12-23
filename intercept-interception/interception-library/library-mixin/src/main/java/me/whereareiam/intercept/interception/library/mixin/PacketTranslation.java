package me.whereareiam.intercept.interception.library.mixin;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.OutgoingMessages;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * Translates what a NeoForge server sends: each system message, action bar and disconnect reason is rendered and given
 * to the interceptor in the player's language, as {@link VanillaText}. A message nothing changed is sent as it was, so
 * the client renders the game's own keys itself.
 *
 * <p>A player is kicked from the world or while the game configures their client, or their login is refused before that,
 * and all three reasons are translated.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PacketTranslation implements RuntimeLifecycle {
	private static volatile @Nullable PacketTranslation active;

	private final @NotNull OutgoingMessages<Component> messages;

	/**
	 * Rewrites a packet on its way to a player; called by the Mixin for every packet.
	 *
	 * @param connection the connection the packet is sent through
	 * @param packet     the packet
	 * @return the packet to send
	 */
	public static @NotNull Packet<?> rewrite(@NotNull Connection connection, @NotNull Packet<?> packet) {
		PacketTranslation current = active;
		if (current == null) return packet;

		return switch (packet) {
			case ClientboundSystemChatPacket chat -> {
				Surface surface = chat.overlay() ? Surface.ACTION_BAR : Surface.CHAT;
				Component content = current.translate(surface, chat.content(), connection);
				yield content == null ? packet : new ClientboundSystemChatPacket(content, chat.overlay());
			}
			case ClientboundSetActionBarTextPacket bar -> {
				Component text = current.translate(Surface.ACTION_BAR, bar.text(), connection);
				yield text == null ? packet : new ClientboundSetActionBarTextPacket(text);
			}
			case ClientboundDisconnectPacket disconnect -> {
				Component reason = current.translate(Surface.KICK, disconnect.reason(), connection);
				yield reason == null ? packet : new ClientboundDisconnectPacket(reason);
			}
			case ClientboundLoginDisconnectPacket refusal -> {
				Component reason = current.translate(Surface.KICK, refusal.getReason(), connection);
				yield reason == null ? packet : new ClientboundLoginDisconnectPacket(reason);
			}
			default -> packet;
		};
	}

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.INTERCEPTION;
	}

	@Override
	public void initialize() {
		active = this;
	}

	@Override
	public void shutdown() {
		active = null;
	}

	private @Nullable Component translate(Surface surface, Component content, Connection connection) {
		Receiver receiver = Receiver.of(connection.getPacketListener());
		if (receiver == null) return null;

		Locale language = messages.language(receiver.uniqueId());

		return messages.translate(surface, content, new VanillaText(receiver.registries()), language);
	}

	/**
	 * The player at the other end of a connection.
	 *
	 * @param uniqueId   who they are, or {@code null} until the game has verified their login
	 * @param registries the registries of their server
	 */
	private record Receiver(@Nullable UUID uniqueId, @NotNull RegistryAccess registries) {
		private static @Nullable Receiver of(@Nullable PacketListener listener) {
			return switch (listener) {
				case ServerGamePacketListenerImpl game -> {
					ServerPlayer player = game.player;
					yield new Receiver(player.getUUID(), player.registryAccess());
				}
				case JoiningPlayer player -> new Receiver(player.intercept$uniqueId(), player.intercept$registryAccess());
				case null, default -> null;
			};
		}
	}
}
