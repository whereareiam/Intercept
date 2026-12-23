package me.whereareiam.intercept.platform.velocity;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent.PreLoginComponentResult;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.Surface;
import me.whereareiam.intercept.interception.library.AdventureText;
import me.whereareiam.intercept.interception.library.OutgoingMessages;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.StartupPhase;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Translates the reason a plugin refuses a login with, after every other plugin had its say. Velocity itself would
 * render the reason's keys in the proxy's language, because the client has not told its own yet.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class RefusedLogins implements RuntimeLifecycle {
	private final @NotNull ProxyServer proxy;
	private final @NotNull PluginContainer container;
	private final @NotNull OutgoingMessages<Component> messages;

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.INTERCEPTION;
	}

	@Override
	public void initialize() {
		proxy.getEventManager().register(container, this);
	}

	@Override
	public void shutdown() {
		proxy.getEventManager().unregisterListener(container, this);
	}

	// Who logs in is only claimed here, so nothing is read for them and the reason is in the default language.
	@Subscribe(priority = Short.MIN_VALUE)
	public void onPreLogin(@NotNull PreLoginEvent event) {
		event.getResult().getReasonComponent()
				.map(reason -> translated(reason, null))
				.ifPresent(reason -> event.setResult(PreLoginComponentResult.denied(reason)));
	}

	// VelocityPlayers comes before this and has read the player's languages.
	@Subscribe(priority = Short.MIN_VALUE)
	public void onLogin(@NotNull LoginEvent event) {
		event.getResult().getReasonComponent()
				.map(reason -> translated(reason, event.getPlayer().getUniqueId()))
				.ifPresent(reason -> event.setResult(ComponentResult.denied(reason)));
	}

	private @Nullable Component translated(Component reason, @Nullable UUID player) {
		return messages.translate(Surface.KICK, reason, AdventureText.KEYED, messages.language(player));
	}
}
