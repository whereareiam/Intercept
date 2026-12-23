package me.whereareiam.intercept.platform.paper;

import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.event.UserDisconnectEvent;
import com.github.retrooper.packetevents.netty.channel.ChannelHelper;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.login.server.WrapperLoginServerDisconnect;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.Surface;
import me.whereareiam.intercept.interception.library.AdventureText;
import me.whereareiam.intercept.interception.library.OutgoingMessages;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.UUID;

/**
 * Translates the reason a login is refused with, by the whitelist, a ban, a full server or a plugin. Plugins can
 * refuse it in several events, one after another, so only the packet has the reason the player gets. Paper leaves the
 * keys in it, because the client has not told its language yet.
 *
 * <p>PacketEvents knows who a connection belongs to once the login has succeeded, so until then it is found by its
 * address.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class RefusedLogins implements PacketListener {
	private final @NotNull OutgoingMessages<Component> messages;
	private final @NotNull PaperPlayers players;

	@Override
	public void onPacketSend(@NotNull PacketSendEvent event) {
		if (event.getPacketType() != PacketType.Login.Server.DISCONNECT) return;

		WrapperLoginServerDisconnect packet = new WrapperLoginServerDisconnect(event);
		UUID player = players.player(ChannelHelper.remoteAddress(event.getChannel()));
		Locale language = messages.language(player);
		Component reason = messages.translate(Surface.KICK, packet.getReason(), AdventureText.KEYED, language);
		if (reason == null) return;

		packet.setReason(reason);
		event.markForReEncode(true);
	}

	// Paper tells the end of a login only when the game had begun to verify it, which is not certain for a refused one.
	@Override
	public void onUserDisconnect(@NotNull UserDisconnectEvent event) {
		if (event.getUser().getUUID() == null) players.loginEnded(ChannelHelper.remoteAddress(event.getUser().getChannel()));
	}
}
