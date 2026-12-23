package me.whereareiam.intercept.integration.placeholderapi;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Intercept's placeholders in PlaceholderAPI, which are the {@link LanguagePlaceholder}s of an online player.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class InterceptExpansion extends PlaceholderExpansion implements RuntimeLifecycle {
	private final @NotNull LanguageService languages;

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.INTEGRATIONS;
	}

	@Override
	public void initialize() {
		register();
	}

	@Override
	public void shutdown() {
		unregister();
	}

	@Override
	public @NotNull String getIdentifier() {
		return "intercept";
	}

	@Override
	public @NotNull String getAuthor() {
		return "whereareiam";
	}

	@Override
	public @NotNull String getVersion() {
		return "1";
	}

	@Override
	public boolean persist() {
		return true;
	}

	@Override
	public @Nullable String onRequest(@Nullable OfflinePlayer player, @NotNull String parameters) {
		if (!(player instanceof Player online)) return null;

		return LanguagePlaceholder.of(parameters)
				.map(placeholder -> placeholder.show(languages.effective(online.getUniqueId())))
				.orElse(null);
	}
}
