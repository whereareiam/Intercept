package me.whereareiam.intercept.platform.paper;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.UserDisconnectEvent;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientSettings;
import com.github.retrooper.packetevents.wrapper.configuration.client.WrapperConfigClientSettings;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientSettings;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageApplier;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.semantica.format.adventure.MinecraftLocales;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Takes the language each client reports and tells the server the player's chosen language in place of it. When a player
 * changes their choice, their last settings are replayed to the server with the new language, so the server's own view
 * of the player's locale follows at once.
 *
 * <p>The language service is looked up lazily: it applies choices through this class.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class ClientLocales implements LanguageApplier, PacketListener {
	private final @NotNull Provider<LanguageService> languages;
	private final Map<UUID, Reported> reported = new ConcurrentHashMap<>();

	@Override
	public void onPacketReceive(@NotNull PacketReceiveEvent event) {
		UUID player = event.getUser().getUUID();
		if (player == null) return;

		if (event.getPacketType() == PacketType.Play.Client.CLIENT_SETTINGS) {
			WrapperPlayClientSettings settings = new WrapperPlayClientSettings(event);
			reported.put(player, new Reported(settings.getLocale(), settings));
			pass(event, player, settings);
			return;
		}

		if (event.getPacketType() == PacketType.Configuration.Client.CLIENT_SETTINGS) {
			WrapperConfigClientSettings settings = new WrapperConfigClientSettings(event);
			Reported first = new Reported(settings.getLocale(), null);
			reported.merge(player, first, (known, next) -> new Reported(next.code(), known.settings()));
			pass(event, player, settings);
		}
	}

	@Override
	public void onUserDisconnect(@NotNull UserDisconnectEvent event) {
		if (event.getUser().getUUID() != null) reported.remove(event.getUser().getUUID());
	}

	@Override
	public void apply(@NotNull UUID player, @Nullable Locale language) {
		Reported known = reported.get(player);
		if (known == null || known.settings() == null) return;

		User user = user(player).orElse(null);
		if (user == null || user.getConnectionState() != ConnectionState.PLAY) return;

		WrapperPlayClientSettings replay = known.settings();
		replay.setLocale(language == null ? known.code() : MinecraftLocales.toCode(language));
		PacketEvents.getAPI().getProtocolManager().receivePacketSilently(user.getChannel(), replay);
	}

	// The language service learns the client's language, the server the chosen one.
	private void pass(PacketReceiveEvent event, UUID player, WrapperCommonClientSettings<?> settings) {
		String code = settings.getLocale();
		languages.get().report(player, MinecraftLocales.toLocale(code));

		String chosen = languages.get().chosen(player).map(MinecraftLocales::toCode).orElse(code);
		if (chosen.equals(code)) return;

		settings.setLocale(chosen);
		event.markForReEncode(true);
	}

	private static Optional<User> user(UUID player) {
		return PacketEvents.getAPI().getProtocolManager().getUsers().stream()
				.filter(user -> player.equals(user.getUUID()))
				.findFirst();
	}

	/**
	 * What a client reported last.
	 *
	 * @param code     its locale code
	 * @param settings the settings it sent from the world, or {@code null} while it has sent none there
	 */
	private record Reported(@NotNull String code, @Nullable WrapperPlayClientSettings settings) {
	}
}
