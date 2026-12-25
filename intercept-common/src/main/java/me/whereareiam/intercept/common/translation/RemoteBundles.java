package me.whereareiam.intercept.common.translation;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.common.language.ConfiguredLanguages;
import me.whereareiam.intercept.config.Settings;
import me.whereareiam.semantica.source.Source;
import me.whereareiam.semantica.source.http.BundleLayout;
import me.whereareiam.semantica.source.http.HttpSource;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * The translation bundles {@code settings.yml} has downloaded over HTTP. It remembers what the catalog loaded last, so
 * a publication can compare a message with the remote text.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class RemoteBundles {
	private final @NotNull Provider<Settings> settings;
	private final @NotNull ConfiguredLanguages languages;
	private final @NotNull Folders folders;
	private final @Named("intercept") @NotNull Logger logger;

	private volatile Source.Content loaded = Source.Content.empty();
	private volatile Map<String, String> palette = Map.of();

	/**
	 * Returns the bundles as a source for the catalog.
	 *
	 * @return the source, or empty when the bundles are off or {@code settings.yml} does not say where they are
	 */
	public @NotNull Optional<Source> source() {
		Settings.Remote bundles = settings.get().getRemote();
		if (!bundles.isEnabled()) return Optional.empty();

		if (bundles.getUrl().isBlank() || bundles.getProduct().isBlank()) {
			logger.warning("Remote bundles are enabled in settings.yml but have no url or product; they stay off");
			return Optional.empty();
		}

		return Optional.of(new RememberedSource(download(bundles)));
	}

	/**
	 * Returns the remote text for a key, as last downloaded.
	 *
	 * @param language the language
	 * @param key      the key
	 * @return the text, or empty when the bundles have none or are off
	 */
	public @NotNull Optional<String> text(@NotNull Locale language, @NotNull String key) {
		return Optional.ofNullable(loaded.entries(language).get(key)).map(Source.Entry::text);
	}

	/**
	 * Returns how the bundles' named styles look, as last downloaded.
	 *
	 * @return the looks by style, empty when the bundles have none or are off
	 */
	public @NotNull Map<String, String> palette() {
		return palette;
	}

	private HttpSource download(Settings.Remote bundles) {
		return HttpSource.builder(URI.create(bundles.getUrl()))
				.product(bundles.getProduct())
				.layout(BundleLayout.of(bundles.getManifest(), bundles.getBundle()))
				.prefixes(bundles.getPrefixes().toArray(String[]::new))
				.locales(languages.available())
				.interval(bundles.getInterval())
				.cache(folders.cache("remote"))
				.build();
	}

	/**
	 * Passes on what another source loads, and leaves it in {@link #loaded} and {@link #palette}.
	 */
	@RequiredArgsConstructor
	private final class RememberedSource implements Source {
		private final @NotNull HttpSource source;

		@Override
		public @NotNull String getName() {
			return source.getName();
		}

		@Override
		public @NotNull Content load() throws IOException {
			Content content = source.load();
			loaded = content;
			palette = source.getPalette();

			return content;
		}

		@Override
		public @NotNull AutoCloseable watch(@NotNull Runnable onChange) {
			return source.watch(onChange);
		}
	}
}
