package me.whereareiam.intercept.common.translation;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.config.Settings;
import me.whereareiam.semantica.format.adventure.Palette;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * How the named styles look on this server, in every plugin's texts: the palette the remote bundles bring, with the
 * looks {@code settings.yml} replaces.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class ServerPalette implements Supplier<Palette> {
	private final @NotNull Provider<Settings> settings;
	private final @NotNull RemoteBundles remote;
	private final @Named("intercept") @NotNull Logger logger;

	private volatile Composed composed;

	/**
	 * Returns the palette, the same one until the bundles bring another.
	 *
	 * @return the palette
	 */
	@Override
	public @NotNull Palette get() {
		Map<String, String> shared = remote.getPalette();
		Composed current = composed;
		if (current != null && current.shared().equals(shared)) return current.palette();

		Palette network = apply(Palette.defaults(), shared, "the remote bundles");
		Palette own = apply(network, settings.get().getPalette(), "settings.yml");
		composed = new Composed(shared, own);

		return own;
	}

	// Each look alone, so one this version cannot read leaves the others in use.
	private Palette apply(Palette base, Map<String, String> looks, String origin) {
		Palette palette = base;
		for (Map.Entry<String, String> look : looks.entrySet()) {
			try {
				palette = palette.with(Map.of(look.getKey(), look.getValue()));
			} catch (IllegalArgumentException exception) {
				logger.warning("The palette of " + origin + " has a style that is not used: " + exception.getMessage());
			}
		}

		return palette;
	}

	private record Composed(Map<String, String> shared, Palette palette) {
	}
}
