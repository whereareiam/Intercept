package me.whereareiam.intercept.common.translation;

import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.common.language.ConfiguredLanguages;
import me.whereareiam.intercept.config.Settings;
import me.whereareiam.semantica.format.adventure.Palette;
import me.whereareiam.semantica.format.adventure.StyleTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ServerPaletteTest {
	private static final Palette.Look ORANGE = new Palette.Look(0xF38A26, false);
	private static final Palette.Look BLUE = new Palette.Look(0x6BAEFA, true);

	@TempDir
	Path dataPath;

	private final Settings settings = new Settings();

	@Test
	void theBundlesPaletteIsUsedOnceDownloadedAndAServersOwnLooksWin() throws Exception {
		Map<String, String> network = Map.of("topic", "#F38A26", "heading", "#F38A26");
		try (BundleServer server = new BundleServer(Map.of(Locale.ENGLISH, Map.of("test.title", "Title")), network)) {
			settings.setRemote(server.settings());
			settings.setPalette(Map.of("heading", "#6BAEFA bold"));
			RemoteBundles remote = remote();
			ServerPalette palette = new ServerPalette(() -> settings, remote, Logger.getAnonymousLogger());
			assertEquals(Palette.defaults().look(StyleTag.TOPIC), palette.get().look(StyleTag.TOPIC));

			remote.source().orElseThrow().load();

			assertEquals(ORANGE, palette.get().look(StyleTag.TOPIC));
			assertEquals(BLUE, palette.get().look(StyleTag.HEADING));
			assertSame(palette.get(), palette.get());
		}
	}

	@Test
	void aLookThatCannotBeReadLeavesTheOthers() {
		settings.setPalette(Map.of("topic", "#F38A26", "sparkle", "#FFFFFF", "bad", "red"));
		Palette palette = new ServerPalette(() -> settings, remote(), Logger.getAnonymousLogger()).get();

		assertEquals(ORANGE, palette.look(StyleTag.TOPIC));
		assertEquals(Palette.defaults().look(StyleTag.BAD), palette.look(StyleTag.BAD));
	}

	private RemoteBundles remote() {
		ConfiguredLanguages languages = new ConfiguredLanguages(() -> settings);

		return new RemoteBundles(() -> settings, languages, new Folders(dataPath), Logger.getAnonymousLogger());
	}
}
