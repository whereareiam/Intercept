package me.whereareiam.intercept.platform;

import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.intercept.adapter.command.CommandSource;
import me.whereareiam.intercept.common.translation.AdventureFormat;
import me.whereareiam.intercept.language.LanguageApplier;
import me.whereareiam.intercept.lifecycle.LibraryLoader;
import me.whereareiam.intercept.platform.format.AdventureV5Format;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * A platform without a server: no libraries to load, no players and commands nobody types.
 */
final class TestPlatform extends PlatformConfiguration {
	TestPlatform(@NotNull Path dataPath) {
		super(dataPath, Logger.getAnonymousLogger());
	}

	@Override
	protected void configurePlatform() {
	}

	@Override
	protected @NotNull Class<? extends LibraryLoader> libraryLoader() {
		return LibrariesOnTheClassPath.class;
	}

	@Override
	protected @NotNull Class<? extends AdventureFormat> adventureFormat() {
		return AdventureV5Format.class;
	}

	@Override
	protected @NotNull Class<? extends LanguageApplier> languageApplier() {
		return NoPlayers.class;
	}

	@Override
	protected @NotNull Class<? extends Provider<CommandManager<CommandSource>>> commandManager() {
		return UnregisteredCommands.class;
	}

	private static final class LibrariesOnTheClassPath implements LibraryLoader {
		@Override
		public void load(@NotNull String... groups) {
		}
	}

	private static final class NoPlayers implements LanguageApplier {
		@Override
		public void apply(@NotNull UUID uniqueId, @Nullable Locale language) {
		}
	}

	@Singleton
	private static final class UnregisteredCommands implements Provider<CommandManager<CommandSource>> {
		@Override
		public CommandManager<CommandSource> get() {
			return new CommandManager<>(
					ExecutionCoordinator.simpleCoordinator(),
					CommandRegistrationHandler.nullCommandRegistrationHandler()
			) {
				@Override
				public boolean hasPermission(@NotNull CommandSource source, @NotNull String permission) {
					return source.hasPermission(permission);
				}
			};
		}
	}
}
