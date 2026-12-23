package me.whereareiam.intercept.common.language;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.model.config.Settings;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The languages {@code settings.yml} names by their tags.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class ConfiguredLanguages {
	private final @NotNull Provider<Settings> settings;

	/**
	 * Returns the languages players may choose, which the remote bundles are downloaded in.
	 *
	 * @return the available languages
	 */
	public @NotNull Set<Locale> available() {
		return settings.get().getLanguages().stream()
				.map(Locale::forLanguageTag)
				.collect(Collectors.toUnmodifiableSet());
	}

	/**
	 * Returns the language of a text that has none in the language asked for.
	 *
	 * @return the default language
	 */
	public @NotNull Locale defaultLanguage() {
		return Locale.forLanguageTag(settings.get().getDefaultLanguage());
	}
}
