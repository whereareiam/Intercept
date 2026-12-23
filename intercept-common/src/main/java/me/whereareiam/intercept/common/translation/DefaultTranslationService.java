package me.whereareiam.intercept.common.translation;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.StartupPhase;
import me.whereareiam.intercept.model.config.Settings;
import me.whereareiam.intercept.model.shared.SharedSnapshot;
import me.whereareiam.intercept.translation.TranslationService;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import me.whereareiam.semantica.source.Source;
import me.whereareiam.semantica.source.file.FileSource;
import me.whereareiam.semantica.source.http.BundleLayout;
import me.whereareiam.semantica.source.http.HttpSource;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Owns the one Semantica on this instance. Its layers, lowest first: Intercept's own defaults, the remote
 * bundles, the shared messages from the database and this server's {@code translations/local/}.
 *
 * <p>Its translator, from the platform's {@link AdventureFormat}, is registered in Adventure's {@link GlobalTranslator}
 * as the authority, so the translators that plugins register for their own keys step aside whenever the network has the
 * key.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class DefaultTranslationService implements TranslationService, RuntimeLifecycle {
	public static final String DEFAULTS = "defaults";
	public static final String REMOTE = "remote";
	public static final String SHARED = "shared";
	public static final String LOCAL = "local";

	private static final int LOCAL_PRIORITY = Layer.OVERRIDES + 100;
	private static final String[] DEFAULT_FILES = {"en/intercept.yml"};
	private static final TagPolicy TAGS = TagPolicy.defaults();

	private final @NotNull Provider<Settings> settings;
	private final @NotNull Configura configura;
	private final @NotNull Folders folders;
	private final @Named("intercept") @NotNull Logger logger;
	private final @NotNull AdventureFormat format;

	private Semantica semantica;
	private Translator translator;
	private RememberingSource remote;

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.CATALOG;
	}

	@Override
	public void initialize() {
		Settings settings = this.settings.get();
		Path defaults = defaults();

		Semantica.Builder builder = Semantica.builder()
				.syntax(new IcuSyntax())
				.defaultLocale(defaultLanguage())
				.layer(Layer.owned(DEFAULTS, FileSource.of(defaults, configura), Layer.DEFAULTS))
				.layer(Layer.owned(SHARED, new SharedSource(SharedSnapshot.EMPTY), Layer.OVERRIDES))
				.layer(Layer.owned(LOCAL, FileSource.builder(folders.local(), configura).skip(Folders.RULES).build(), LOCAL_PRIORITY))
				.check(format.check(TAGS))
				.issues(issue -> logger.warning(issue.toString()))
				.watch(true);

		addRemote(builder, settings.getRemote());
		semantica = builder.build();
		translator = format.authority(semantica, TAGS);
		GlobalTranslator.translator().addSource(translator);
	}

	private @NotNull Path defaults() {
		try {
			return writeDefaults();
		} catch (IOException exception) {
			throw new UncheckedIOException("Cannot write Intercept's default messages", exception);
		}
	}

	@Override
	public void shutdown() {
		if (translator != null) GlobalTranslator.translator().removeSource(translator);
		if (semantica != null) semantica.close();

		translator = null;
		semantica = null;
	}

	@Override
	public boolean has(@NotNull String key) {
		return semantica().has(key);
	}

	@Override
	public @NotNull Component render(@NotNull String key, @NotNull Map<String, String> arguments, @NotNull Locale language) {
		Message message = Message.of(key);
		for (Map.Entry<String, String> argument : arguments.entrySet()) message = message.with(argument.getKey(), argument.getValue());
		return format.render(TAGS, semantica().resolve(message, language));
	}

	@Override
	public void reload() {
		semantica().reload();
	}

	/**
	 * Calls a listener with every change of the catalog, whatever made it: another shared layer, a reload, an edited
	 * file or a new remote bundle. The new texts are in use by then.
	 *
	 * @param listener the listener, called on the thread that made the change; other changes wait for it
	 */
	public void onChange(@NotNull Runnable listener) {
		semantica().onChange(ignored -> listener.run());
	}

	/**
	 * Replaces the shared layer with another revision.
	 *
	 * @param snapshot what the network shares
	 */
	public void useShared(@NotNull SharedSnapshot snapshot) {
		semantica().replace(SHARED, Layer.owned(SHARED, new SharedSource(snapshot), Layer.OVERRIDES));
	}

	/**
	 * Returns the remote text for a key, as last downloaded.
	 *
	 * @param language the language
	 * @param key      the key
	 * @return the text, or empty when the remote bundles have none or are off
	 */
	public @NotNull Optional<String> remoteText(@NotNull Locale language, @NotNull String key) {
		if (remote == null) return Optional.empty();

		Source.Entry entry = remote.last().entries(language).get(key);
		return Optional.ofNullable(entry).map(Source.Entry::text);
	}

	/**
	 * Returns the languages players may choose.
	 *
	 * @return the languages from {@code settings.yml}
	 */
	public @NotNull Set<Locale> languages() {
		return settings.get().getLanguages().stream()
				.map(Locale::forLanguageTag)
				.collect(Collectors.toUnmodifiableSet());
	}

	/**
	 * Returns the language of a text that has none in the language asked for.
	 *
	 * @return the default language from {@code settings.yml}
	 */
	public @NotNull Locale defaultLanguage() {
		return Locale.forLanguageTag(settings.get().getDefaultLanguage());
	}

	private Semantica semantica() {
		Semantica current = semantica;
		if (current == null) throw new IllegalStateException("The catalog has not started");

		return current;
	}

	private void addRemote(Semantica.Builder builder, Settings.Remote bundles) {
		if (!bundles.isEnabled()) return;
		if (bundles.getUrl().isBlank() || bundles.getProduct().isBlank()) {
			logger.warning("Remote bundles are enabled in settings.yml but have no url or product; they stay off");
			return;
		}

		remote = new RememberingSource(remoteSource(bundles));
		builder.layer(Layer.owned(REMOTE, remote, Layer.SHARED));
	}

	private HttpSource remoteSource(Settings.Remote bundles) {
		return HttpSource.builder(URI.create(bundles.getUrl()))
				.product(bundles.getProduct())
				.layout(BundleLayout.of(bundles.getManifest(), bundles.getBundle()))
				.prefixes(bundles.getPrefixes().toArray(String[]::new))
				.locales(languages())
				.interval(bundles.getInterval())
				.cache(folders.cache("remote"))
				.build();
	}

	// Intercept's own texts ship in the jar; they are copied out so the file source reads them like any folder.
	private Path writeDefaults() throws IOException {
		Path folder = folders.cache("defaults");
		for (String file : DEFAULT_FILES) {
			Path target = folder.resolve(file);
			Files.createDirectories(target.getParent());

			try (InputStream input = resource("messages/" + file)) {
				Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
			}
		}

		return folder;
	}

	private static InputStream resource(String path) throws IOException {
		InputStream input = DefaultTranslationService.class.getClassLoader().getResourceAsStream(path);
		if (input == null) throw new IOException("The jar has no " + path);

		return input;
	}

	/**
	 * Keeps what a source loaded last, so a publication can compare a message with the remote text.
	 */
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	private static final class RememberingSource implements Source {
		private final Source source;
		private volatile Content last = Content.empty();

		@Override
		public @NotNull String getName() {
			return source.getName();
		}

		@Override
		public @NotNull Content load() throws IOException {
			Content content = source.load();
			last = content;

			return content;
		}

		@Override
		public @NotNull AutoCloseable watch(@NotNull Runnable onChange) {
			return source.watch(onChange);
		}

		private @NotNull Content last() {
			return last;
		}
	}
}
