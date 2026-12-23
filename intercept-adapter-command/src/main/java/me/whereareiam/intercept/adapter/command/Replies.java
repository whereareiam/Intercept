package me.whereareiam.intercept.adapter.command;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.command.CommandSource;
import me.whereareiam.intercept.common.translation.AdventureFormat;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.translation.GlobalTranslator;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Answers a command with one of Intercept's keys and named arguments, rendered through Adventure's global translator
 * in the language the source sees. The arguments come from the platform's {@link AdventureFormat}, so Intercept's
 * authority reads them by name. Rendering here, rather than when the host sends it, keeps a reply right in the same
 * tick a player changes their language.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class Replies {
	// The language the console is answered in.
	private static final Locale CONSOLE = Locale.ENGLISH;

	private final @NotNull LanguageService languages;
	private final @NotNull AdventureFormat format;

	/**
	 * Sends a key to a command's source.
	 *
	 * @param source    who ran the command
	 * @param key       the key, such as {@code intercept.language.chosen}
	 * @param arguments named arguments, each of a kind a message shows
	 */
	public void send(@NotNull CommandSource source, @NotNull String key, @NotNull Map<String, ? extends Value> arguments) {
		List<ComponentLike> named = new ArrayList<>();
		arguments.forEach((name, value) -> named.add(format.argument(name, value)));

		UUID player = source.uniqueId();
		Locale language = player == null ? CONSOLE : languages.effective(player);
		source.send(GlobalTranslator.render(Component.translatable(key, named), language));
	}
}
