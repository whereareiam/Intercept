package me.whereareiam.intercept.testing.probe.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.RawCommand;
import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A plugin as Intercept meets them, which knows nothing of it. It bans players, which Velocity itself cannot: it sends
 * them away and refuses every login after that, with a reason it does not translate.
 */
public final class ProbePlugin {
	private final ProxyServer proxy;
	// The banned players, by name, and the reason each of them reads.
	private final Map<String, Component> banned = new ConcurrentHashMap<>();

	@Inject
	public ProbePlugin(ProxyServer proxy) {
		this.proxy = proxy;
	}

	@Subscribe
	public void onInitialize(ProxyInitializeEvent event) {
		CommandManager commands = proxy.getCommandManager();
		RawCommand ban = this::ban;

		commands.register(commands.metaBuilder("probe-ban").plugin(this).build(), ban);
	}

	@Subscribe
	public void onLogin(LoginEvent event) {
		Component reason = banned.get(event.getPlayer().getUsername());
		if (reason != null) event.setResult(ComponentResult.denied(reason));
	}

	private void ban(RawCommand.Invocation command) {
		String[] words = command.arguments().split(" ", 2);
		Component reason = Component.text(words[1]);

		banned.put(words[0], reason);
		proxy.getPlayer(words[0]).ifPresent(player -> player.disconnect(reason));
		command.source().sendMessage(Component.text("Banned " + words[0] + "."));
	}
}
