package me.whereareiam.intercept.common.translation;

import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.common.language.ConfiguredLanguages;
import me.whereareiam.intercept.model.config.Settings;
import me.whereareiam.semantica.source.Source;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RemoteBundlesTest {
	private final Settings settings = new Settings();

	@TempDir
	Path dataPath;

	@Test
	void theBundlesOfTheAvailableLanguagesAreLoadedAndRemembered() throws Exception {
		settings.setLanguages(List.of("en", "de"));

		try (BundleServer server = new BundleServer(Map.of(
				Locale.ENGLISH, Map.of("game.menu.title", "Menu"),
				Locale.GERMAN, Map.of("game.menu.title", "Menü"),
				Locale.FRENCH, Map.of("game.menu.title", "Le menu")
		))) {
			settings.setRemote(server.settings());
			RemoteBundles bundles = bundles();
			assertEquals(Optional.empty(), bundles.text(Locale.GERMAN, "game.menu.title"));

			Source.Content content = bundles.source().orElseThrow().load();

			assertEquals(Set.of(Locale.ENGLISH, Locale.GERMAN), content.getLocales());
			assertEquals(Optional.of("Menü"), bundles.text(Locale.GERMAN, "game.menu.title"));
			assertEquals(Optional.empty(), bundles.text(Locale.GERMAN, "game.menu.close"));
		}
	}

	@Test
	void bundlesThatAreOffOrHaveNoAddressAreNoSource() {
		assertEquals(Optional.empty(), bundles().source());

		settings.getRemote().setEnabled(true);
		settings.getRemote().setUrl("https://translations.example.org");
		assertEquals(Optional.empty(), bundles().source());
	}

	private RemoteBundles bundles() {
		return new RemoteBundles(
				() -> settings,
				new ConfiguredLanguages(() -> settings),
				new Folders(dataPath),
				Logger.getAnonymousLogger()
		);
	}
}
