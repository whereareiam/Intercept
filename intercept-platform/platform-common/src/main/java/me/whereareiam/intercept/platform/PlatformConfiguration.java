package me.whereareiam.intercept.platform;

import com.google.inject.AbstractModule;
import com.google.inject.Provider;
import com.google.inject.TypeLiteral;
import com.google.inject.name.Names;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.adapter.command.CommandSource;
import me.whereareiam.intercept.common.translation.AdventureFormat;
import me.whereareiam.intercept.language.LanguageApplier;
import me.whereareiam.intercept.lifecycle.LibraryLoader;
import org.incendo.cloud.CommandManager;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * What a platform has to provide: its folder, its logger, how it loads libraries, semantica's format of the Adventure
 * it runs, how it applies a chosen language and the Cloud command manager Intercept's commands go on.
 */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class PlatformConfiguration extends AbstractModule {
	private final @NotNull Path dataPath;
	@Getter(AccessLevel.PACKAGE)
	private final @NotNull Logger logger;

	@Override
	protected final void configure() {
		bind(Path.class).annotatedWith(Names.named("dataPath")).toInstance(dataPath);
		bind(Logger.class).annotatedWith(Names.named("intercept")).toInstance(logger);
		bind(LibraryLoader.class).to(libraryLoader());
		bind(AdventureFormat.class).to(adventureFormat());
		bind(LanguageApplier.class).to(languageApplier());
		bind(new TypeLiteral<CommandManager<CommandSource>>() {
		}).toProvider(commandManager());

		configurePlatform();
	}

	/**
	 * Binds what only this platform has, such as its listeners and packet library.
	 */
	protected abstract void configurePlatform();

	/**
	 * Returns how this platform loads runtime libraries.
	 *
	 * @return the loader's class
	 */
	protected abstract @NotNull Class<? extends LibraryLoader> libraryLoader();

	/**
	 * Returns semantica's format of the Adventure this platform runs, which the catalog's authority and its rendering
	 * use.
	 *
	 * @return the format's class
	 */
	protected abstract @NotNull Class<? extends AdventureFormat> adventureFormat();

	/**
	 * Returns how this platform makes a player see their chosen language.
	 *
	 * @return the applier's class
	 */
	protected abstract @NotNull Class<? extends LanguageApplier> languageApplier();

	/**
	 * Returns the provider of this platform's command manager.
	 *
	 * @return the provider's class
	 */
	protected abstract @NotNull Class<? extends Provider<CommandManager<CommandSource>>> commandManager();
}
