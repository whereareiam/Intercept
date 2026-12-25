package me.whereareiam.intercept.platform.format;

import com.google.inject.Singleton;
import me.whereareiam.intercept.common.translation.AdventureFormat;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.format.adventure.Palette;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import me.whereareiam.semantica.format.adventure.v5.AdventureRenderer;
import me.whereareiam.semantica.format.adventure.v5.AdventureTranslator;
import me.whereareiam.semantica.issue.Check;
import me.whereareiam.semantica.message.ResolvedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.translation.Translator;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Semantica's format for Adventure 5, {@code format-adventure-v5}, which Paper and Velocity run. It keeps one
 * renderer per tag policy.
 */
@Singleton
public final class AdventureV5Format implements AdventureFormat {
	private final Map<TagPolicy, AdventureRenderer> renderers = new ConcurrentHashMap<>();

	@Override
	public @NotNull Check check(@NotNull TagPolicy policy) {
		return renderer(policy).check();
	}

	@Override
	public @NotNull Component render(@NotNull TagPolicy policy, @NotNull ResolvedMessage message) {
		return renderer(policy).render(message);
	}

	@Override
	public @NotNull Translator authority(@NotNull Semantica semantica, @NotNull TagPolicy policy, @NotNull Supplier<Palette> palette) {
		return AdventureTranslator.authority(semantica, AdventureRenderer.of(policy, palette));
	}

	private AdventureRenderer renderer(TagPolicy policy) {
		return renderers.computeIfAbsent(policy, AdventureRenderer::of);
	}
}
