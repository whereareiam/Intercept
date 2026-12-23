package me.whereareiam.intercept.testing.probe.paper;

import io.papermc.paper.event.connection.configuration.AsyncPlayerConnectionConfigureEvent;
import me.whereareiam.intercept.InterceptAPI;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import me.whereareiam.semantica.format.adventure.v5.AdventureRenderer;
import me.whereareiam.semantica.format.adventure.v5.AdventureTranslator;
import me.whereareiam.semantica.format.adventure.v5.TextArgument;
import me.whereareiam.semantica.source.Source;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A plugin as Intercept meets them: it owns a Semantica of its own, registers its translator in Adventure's global
 * translator as every plugin does, and sends its keys with named arguments. It has a text for
 * {@code test.greeting}, which the network has too, and {@code probe.own}, which only it has. It reads a player's
 * chosen language through {@link InterceptAPI}, as plugins that render their own texts do. Told to, it turns a player
 * away while the server configures their game.
 */
public final class ProbePlugin extends JavaPlugin implements Listener {
	// The players to turn away, by name, and the reason each of them reads.
	private final Map<String, Component> turnedAway = new ConcurrentHashMap<>();
	private Translator translator;

	@Override
	public void onEnable() {
		Source texts = new Source() {
			@Override
			public @NotNull String getName() {
				return "probe";
			}

			@Override
			public @NotNull Content load() {
				return Content.builder()
						.put(Locale.ENGLISH, "test.greeting", "The probe greets {player}.", "probe")
						.put(Locale.ENGLISH, "probe.own", "Only the probe knows {player}.", "probe")
						.build();
			}
		};
		Semantica semantica = Semantica.builder()
				.syntax(new IcuSyntax())
				.defaultLocale(Locale.ENGLISH)
				.layer(Layer.of(texts))
				.build();

		translator = AdventureTranslator.of(semantica, Key.key("probe", "texts"), AdventureRenderer.of(TagPolicy.defaults()));
		GlobalTranslator.translator().addSource(translator);
		getServer().getPluginManager().registerEvents(this, this);
	}

	@Override
	public void onDisable() {
		if (translator != null) GlobalTranslator.translator().removeSource(translator);
	}

	@EventHandler
	public void onConfiguration(AsyncPlayerConnectionConfigureEvent event) {
		Component reason = turnedAway.get(event.getConnection().getProfile().getName());
		if (reason != null) event.getConnection().disconnect(reason);
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] arguments) {
		if (command.getName().equals("probe-language")) {
			sender.sendMessage(Component.text("Intercept reports " + chosen(sender) + "."));
			return true;
		}
		if (command.getName().equals("probe-turn-away")) {
			String[] words = String.join(" ", arguments).split(" ", 2);
			turnedAway.put(words[0], Component.text(words[1]));
			sender.sendMessage(Component.text("The probe turns " + words[0] + " away."));
			return true;
		}

		String key = command.getName().equals("probe") ? "test.greeting" : "probe.own";
		sender.sendMessage(Component.translatable(key, TextArgument.of("player", sender.getName())));

		return true;
	}

	private static @NotNull String chosen(@NotNull CommandSender sender) {
		if (!(sender instanceof Player player)) return "no player";

		return InterceptAPI.find()
				.map(intercept -> intercept.languages()
						.chosen(player.getUniqueId())
						.map(Locale::toLanguageTag)
						.orElse("no choice"))
				.orElse("no Intercept");
	}
}
