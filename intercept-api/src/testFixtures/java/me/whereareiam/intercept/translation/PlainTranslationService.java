package me.whereareiam.intercept.translation;

import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.stream.Collectors;

/**
 * {@link TranslationService} without a catalog, for tests: it has every key, and renders a message as its language,
 * its key and its arguments, such as {@code [de essentials.motd player=Alice]}, so a test sees what was asked for.
 */
public final class PlainTranslationService implements TranslationService {
	@Override
	public boolean has(@NotNull String key) {
		return true;
	}

	@Override
	public @NotNull Component render(@NotNull Message message, @NotNull Locale language) {
		String arguments = message.getValues().entrySet().stream()
				.map(argument -> " " + argument.getKey() + "=" + argument.getValue().plain())
				.collect(Collectors.joining());

		return Component.text("[" + language.toLanguageTag() + " " + message.getKey() + arguments + "]");
	}

	@Override
	public void reload() {
	}
}
