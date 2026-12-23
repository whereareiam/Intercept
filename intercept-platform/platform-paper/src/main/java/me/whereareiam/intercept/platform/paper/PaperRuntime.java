package me.whereareiam.intercept.platform.paper;

import me.whereareiam.attache.LibraryManager;
import me.whereareiam.intercept.platform.PlatformRuntime;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Intercept while the plugin is enabled, built once its libraries are loaded. {@link PaperIntercept} only names this
 * class: Paper verifies the plugin's class before that, and {@link PaperConfiguration} is a class of Guice.
 */
final class PaperRuntime extends PlatformRuntime {
	PaperRuntime(@NotNull Plugin plugin, @NotNull LibraryManager libraries) {
		super(new PaperConfiguration(plugin, libraries));
	}
}
