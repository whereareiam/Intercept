package me.whereareiam.intercept.platform.neoforge;

import com.google.inject.Provider;
import com.google.inject.TypeLiteral;
import com.google.inject.multibindings.Multibinder;
import me.whereareiam.intercept.adapter.command.CommandSource;
import me.whereareiam.intercept.common.translation.AdventureFormat;
import me.whereareiam.intercept.interception.OutgoingMessages;
import me.whereareiam.intercept.interception.common.outgoing.DefaultOutgoingMessages;
import me.whereareiam.intercept.interception.library.mixin.PacketTranslation;
import me.whereareiam.intercept.language.LanguageApplier;
import me.whereareiam.intercept.lifecycle.LibraryLoader;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.platform.PlatformConfiguration;
import me.whereareiam.intercept.platform.format.AdventureV4Format;
import me.whereareiam.intercept.platform.neoforge.command.NeoForgeCommandManagerProvider;
import net.minecraft.network.chat.Component;
import org.incendo.cloud.CommandManager;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * NeoForge's part: the game sends keys unrendered, and the Mixin library renders each outgoing system message in the
 * receiver's chosen language, so a choice needs nothing else to take effect.
 */
public final class NeoForgeConfiguration extends PlatformConfiguration {
	public NeoForgeConfiguration(@NotNull Path dataPath, @NotNull Logger logger) {
		super(dataPath, logger);
	}

	@Override
	protected void configurePlatform() {
		// The Mixin library reads the game's own text.
		bind(new TypeLiteral<OutgoingMessages<Component>>() {
		}).to(new TypeLiteral<DefaultOutgoingMessages<Component>>() {
		});

		Multibinder<RuntimeLifecycle> lifecycles = Multibinder.newSetBinder(binder(), RuntimeLifecycle.class);
		lifecycles.addBinding().to(PacketTranslation.class);
		lifecycles.addBinding().to(NeoForgePlayers.class);
	}

	@Override
	protected @NotNull Class<? extends LibraryLoader> libraryLoader() {
		return BundledLibraries.class;
	}

	@Override
	protected @NotNull Class<? extends AdventureFormat> adventureFormat() {
		return AdventureV4Format.class;
	}

	@Override
	protected @NotNull Class<? extends LanguageApplier> languageApplier() {
		return SendTimeLanguage.class;
	}

	@Override
	protected @NotNull Class<? extends Provider<CommandManager<CommandSource>>> commandManager() {
		return NeoForgeCommandManagerProvider.class;
	}
}
