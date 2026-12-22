package me.whereareiam.intercept.interception.library.mixin;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.Surface;
import me.whereareiam.intercept.interception.library.OutgoingMessages;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.StartupPhase;
import me.whereareiam.semantica.format.adventure.MinecraftLocales;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Translates what a NeoForge server sends: each system message, action bar and disconnect reason is rendered and given
 * to the interceptor in the player's language, as {@link VanillaText}. A message nothing changed is sent as it was, so
 * the client renders the game's own keys itself.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PacketTranslation implements RuntimeLifecycle {
	private static volatile @Nullable PacketTranslation active;

	private final @NotNull OutgoingMessages<Component> messages;

	/**
	 * Rewrites a packet on its way to a player; called by the Mixin for every packet.
	 *
	 * @param listener the connection
	 * @param packet   the packet
	 * @return the packet to send
	 */
	public static @NotNull Packet<?> rewrite(@NotNull ServerCommonPacketListenerImpl listener, @NotNull Packet<?> packet) {
		PacketTranslation current = active;
		if (current == null || !(listener instanceof ServerGamePacketListenerImpl game)) return packet;

		ServerPlayer player = game.player;
		return switch (packet) {
			case ClientboundSystemChatPacket chat -> {
				Surface surface = chat.overlay() ? Surface.ACTION_BAR : Surface.CHAT;
				Component content = current.translate(surface, chat.content(), player);
				yield content == null ? packet : new ClientboundSystemChatPacket(content, chat.overlay());
			}
			case ClientboundSetActionBarTextPacket bar -> {
				Component text = current.translate(Surface.ACTION_BAR, bar.text(), player);
				yield text == null ? packet : new ClientboundSetActionBarTextPacket(text);
			}
			case ClientboundDisconnectPacket disconnect -> {
				Component reason = current.translate(Surface.KICK, disconnect.reason(), player);
				yield reason == null ? packet : new ClientboundDisconnectPacket(reason);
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

	private @Nullable Component translate(Surface surface, Component content, ServerPlayer player) {
		Locale client = MinecraftLocales.toLocale(player.clientInformation().language());
		Locale language = messages.language(player.getUUID(), client);

		return messages.translate(surface, content, new VanillaText(player.registryAccess()), language);
	}
}
