package me.whereareiam.intercept.interception.library.packetevents;

import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.wrapper.configuration.server.WrapperConfigServerDisconnect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerActionBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisconnect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSystemChatMessage;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.Surface;
import me.whereareiam.intercept.interception.library.AdventureText;
import me.whereareiam.intercept.interception.library.OutgoingMessages;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Translates outgoing system messages, action bars and disconnect reasons.
 *
 * <p>Player chat travels in its own packet, signed by the sender, and is never touched.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class MessagePacketListener implements PacketListener {
	private static final Map<PacketTypeCommon, Function<PacketSendEvent, ShownText>> SHOWN = Map.of(
			PacketType.Play.Server.SYSTEM_CHAT_MESSAGE, MessagePacketListener::systemMessage,
			PacketType.Play.Server.ACTION_BAR, MessagePacketListener::actionBar,
			PacketType.Play.Server.DISCONNECT, MessagePacketListener::kick,
			PacketType.Configuration.Server.DISCONNECT, MessagePacketListener::kickDuringConfiguration
	);

	private final @NotNull OutgoingMessages<Component> messages;

	@Override
	public void onPacketSend(@NotNull PacketSendEvent event) {
		Function<PacketSendEvent, ShownText> read = SHOWN.get(event.getPacketType());
		if (read == null) return;

		ShownText shown = read.apply(event);
		Locale language = messages.language(event.getUser().getUUID());
		Component translated = messages.translate(shown.surface(), shown.text(), AdventureText.RENDERED, language);
		if (translated == null) return;

		shown.replace().accept(translated);
		event.markForReEncode(true);
	}

	private static ShownText systemMessage(PacketSendEvent event) {
		WrapperPlayServerSystemChatMessage packet = new WrapperPlayServerSystemChatMessage(event);
		Surface surface = packet.isOverlay() ? Surface.ACTION_BAR : Surface.CHAT;

		return new ShownText(surface, packet.getMessage(), packet::setMessage);
	}

	private static ShownText actionBar(PacketSendEvent event) {
		WrapperPlayServerActionBar packet = new WrapperPlayServerActionBar(event);
		return new ShownText(Surface.ACTION_BAR, packet.getActionBarText(), packet::setActionBarText);
	}

	private static ShownText kick(PacketSendEvent event) {
		WrapperPlayServerDisconnect packet = new WrapperPlayServerDisconnect(event);
		return new ShownText(Surface.KICK, packet.getReason(), packet::setReason);
	}

	private static ShownText kickDuringConfiguration(PacketSendEvent event) {
		WrapperConfigServerDisconnect packet = new WrapperConfigServerDisconnect(event);
		return new ShownText(Surface.KICK, packet.getReason(), packet::setReason);
	}

	/**
	 * The text of a packet that shows one.
	 *
	 * @param surface where the player sees it
	 * @param text    the text
	 * @param replace puts another text into the packet
	 */
	private record ShownText(@NotNull Surface surface, @NotNull Component text, @NotNull Consumer<Component> replace) {
	}
}
