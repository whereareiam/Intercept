package me.whereareiam.intercept.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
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
		return Component.text("[" + language.toLanguageTag() + " " + written(message) + "]");
	}

	private static String written(Message message) {
		return message.getKey() + message.getValues().entrySet().stream()
				.map(argument -> " " + argument.getKey() + "=" + written(argument.getValue()))
				.collect(Collectors.joining());
	}

	private static String written(Value value) {
		return value instanceof Value.Nested nested ? "[" + written(nested.value()) + "]" : value.plain();
	}

	@Override
	public void reload() {
	}
}
