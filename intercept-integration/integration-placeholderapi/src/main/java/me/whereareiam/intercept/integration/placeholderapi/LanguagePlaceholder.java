package me.whereareiam.intercept.integration.placeholderapi;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

/**
 * What the placeholders of {@code %intercept_...%} show of the language a player sees.
 */
@RequiredArgsConstructor
enum LanguagePlaceholder {
	/**
	 * {@code %intercept_language%}: its language tag, such as {@code de-AT}.
	 */
	TAG("language", Locale::toLanguageTag),
	/**
	 * {@code %intercept_language_name%}: its name in that language, such as {@code Deutsch}.
	 */
	NAME("language_name", language -> language.getDisplayLanguage(language));

	private final String parameters;
	private final Function<Locale, String> text;

	/**
	 * Finds a placeholder.
	 *
	 * @param parameters what follows {@code intercept_} in it
	 * @return the placeholder, or empty when Intercept has no such one
	 */
	static @NotNull Optional<LanguagePlaceholder> of(@NotNull String parameters) {
		return Arrays.stream(values())
				.filter(placeholder -> placeholder.parameters.equals(parameters))
				.findFirst();
	}

	@NotNull String show(@NotNull Locale language) {
		return text.apply(language);
	}
}
