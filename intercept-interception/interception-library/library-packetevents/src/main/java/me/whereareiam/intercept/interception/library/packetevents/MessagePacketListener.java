package me.whereareiam.intercept.interception.library.packetevents;

import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.configuration.server.WrapperConfigServerDisconnect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerActionBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisconnect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSystemChatMessage;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.Surface;
import me.whereareiam.intercept.interception.library.OutgoingMessages;
import me.whereareiam.intercept.interception.library.TextForm;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Translates outgoing system messages, action bars and disconnect reasons.
 *
 * <p>Player chat travels in its own packet, signed by the sender, and is never touched.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class MessagePacketListener implements PacketListener {
	private static final TextForm<Component> RENDERED = new RenderedText();

	private final @NotNull OutgoingMessages<Component> messages;

	@Override
	public void onPacketSend(@NotNull PacketSendEvent event) {
		if (event.getPacketType() == PacketType.Play.Server.SYSTEM_CHAT_MESSAGE) {
			WrapperPlayServerSystemChatMessage packet = new WrapperPlayServerSystemChatMessage(event);
			Surface surface = packet.isOverlay() ? Surface.ACTION_BAR : Surface.CHAT;
			translate(event, surface, packet.getMessage(), packet::setMessage);
			return;
		}

		if (event.getPacketType() == PacketType.Play.Server.ACTION_BAR) {
			WrapperPlayServerActionBar packet = new WrapperPlayServerActionBar(event);
			translate(event, Surface.ACTION_BAR, packet.getActionBarText(), packet::setActionBarText);
			return;
		}

		if (event.getPacketType() == PacketType.Play.Server.DISCONNECT) {
			WrapperPlayServerDisconnect packet = new WrapperPlayServerDisconnect(event);
			translate(event, Surface.KICK, packet.getReason(), packet::setReason);
			return;
		}

		if (event.getPacketType() == PacketType.Configuration.Server.DISCONNECT) {
			WrapperConfigServerDisconnect packet = new WrapperConfigServerDisconnect(event);
			translate(event, Surface.KICK, packet.getReason(), packet::setReason);
		}
	}

	private void translate(PacketSendEvent event, Surface surface, Component text, Consumer<Component> packet) {
		Locale language = messages.language(event.getUser().getUUID());
		Component translated = messages.translate(surface, text, RENDERED, language);
		if (translated == null) return;

		packet.accept(translated);
		event.markForReEncode(true);
	}

	/**
	 * PacketEvents decodes a packet's text as Adventure's, and the server rendered its keys before it sent them.
	 */
	private static final class RenderedText implements TextForm<Component> {
		@Override
		public @NotNull Component read(@NotNull Component text) {
			return text;
		}

		@Override
		public @NotNull Component render(@NotNull Component text, @NotNull Locale language) {
			return text;
		}

		@Override
		public @NotNull Component write(@NotNull Component text) {
			return text;
		}
	}
}
