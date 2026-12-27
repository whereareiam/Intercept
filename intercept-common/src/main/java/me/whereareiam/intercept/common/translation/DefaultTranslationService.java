package me.whereareiam.intercept.common.translation;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.common.language.ConfiguredLanguages;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import me.whereareiam.intercept.message.TranslationService;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.logging.Logger;

/**
 * Owns the one Semantica on this instance, made of the {@link CatalogLayers}.
 *
 * <p>Its translator, from the platform's {@link AdventureFormat}, is registered in Adventure's {@link GlobalTranslator}
 * as the authority, so the translators that plugins register for their own keys step aside whenever the network has the
 * key. It hands them the {@link ServerPalette} too, so the texts the network does not have look like its own.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class DefaultTranslationService implements TranslationService, RuntimeLifecycle {
	private static final TagPolicy TAGS = TagPolicy.defaults();

	private final @NotNull CatalogLayers layers;
	private final @NotNull ConfiguredLanguages languages;
	private final @NotNull ServerPalette palette;
	private final @NotNull AdventureFormat format;
	private final @Named("intercept") @NotNull Logger logger;

	private Semantica semantica;
	private Translator translator;

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.CATALOG;
	}

	@Override
	public void initialize() {
		Semantica.Builder builder = Semantica.builder()
				.syntax(new IcuSyntax())
				.defaultLocale(languages.defaultLanguage())
				.check(format.check(TAGS))
				.issues(issue -> logger.warning(issue.toString()))
				.watch(true);
		layers.atStart().forEach(builder::layer);

		semantica = builder.build();
		translator = format.authority(semantica, TAGS, palette);
		GlobalTranslator.translator().addSource(translator);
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
	public @NotNull Component render(@NotNull Message message, @NotNull Locale language) {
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
		semantica().replace(CatalogLayers.SHARED, layers.shared(snapshot));
	}

	private Semantica semantica() {
		Semantica current = semantica;
		if (current == null) throw new IllegalStateException("The catalog has not started");

		return current;
	}
}
