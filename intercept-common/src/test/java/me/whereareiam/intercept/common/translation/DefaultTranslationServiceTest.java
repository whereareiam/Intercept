package me.whereareiam.intercept.common.translation;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.common.language.ConfiguredLanguages;
import me.whereareiam.intercept.config.Settings;
import me.whereareiam.intercept.platform.format.AdventureV5Format;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.source.Source;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultTranslationServiceTest {
	@TempDir
	Path dataPath;

	private final List<String> warnings = new ArrayList<>();

	private DefaultTranslationService translations;

	@AfterEach
	void stop() {
		translations.shutdown();
	}

	@Test
	void aMessageForEveryLanguageResolvesInTheReadersLanguageAndRulesAreNoLanguage() throws Exception {
		write("translations/local/all/identica.yml", "username:\n  taken: \"{@game.account.name-taken player=name}\"\n");
		write("translations/local/en/game.yml", "account:\n  name-taken: \"{player} is taken.\"\n");
		write("translations/local/de/game.yml", "account:\n  name-taken: \"{player} ist vergeben.\"\n");
		write("translations/local/rules/essentials.yml", "no-permission:\n  pattern: \"x\"\n  key: game.permission.missing\n");

		start(Set.of());

		Message taken = Message.of("identica.username.taken").with("name", "Alex");
		assertTrue(translations.has("identica.username.taken"));
		assertEquals(List.of(), warnings);
		assertEquals("Alex ist vergeben.", plain(taken, Locale.GERMAN));
		assertEquals("Alex is taken.", plain(taken, Locale.ENGLISH));
	}

	@Test
	void aDeclaredTextIsShownUntilTheServerHasItsOwn() throws Exception {
		write("translations/local/en/test.yml", "changed: \"The server's\"\n");

		start(Set.of(Layer.of(new DeclaredTexts(Map.of("test.changed", "Ours", "test.left", "Ours")), Layer.DEFAULTS)));

		assertEquals("The server's", plain(Message.of("test.changed"), Locale.ENGLISH));
		assertEquals("Ours", plain(Message.of("test.left"), Locale.ENGLISH));
	}

	@Test
	void aDeclaredTextIsShownInTheReadersLanguageOnceTheNetworkTranslatesIt() throws Exception {
		write("translations/local/all/test.yml", "changed: \"{@game.changed}\"\n");
		write("translations/local/en/game.yml", "changed: \"The network's\"\n");
		write("translations/local/de/game.yml", "changed: \"Vom Netzwerk\"\n");

		start(Set.of(Layer.of(new DeclaredTexts(Map.of("test.changed", "Ours")), Layer.DEFAULTS)));

		assertEquals("Vom Netzwerk", plain(Message.of("test.changed"), Locale.GERMAN));
		assertEquals("The network's", plain(Message.of("test.changed"), Locale.ENGLISH));
	}

	private void start(Set<Layer> declared) {
		Logger logger = Logger.getAnonymousLogger();
		logger.addHandler(new Handler() {
			@Override
			public void publish(LogRecord record) {
				warnings.add(record.getMessage());
			}

			@Override
			public void flush() {
			}

			@Override
			public void close() {
			}
		});

		Settings settings = new Settings();
		settings.setLanguages(List.of("en", "de"));
		Folders folders = new Folders(dataPath);
		ConfiguredLanguages languages = new ConfiguredLanguages(() -> settings);
		RemoteBundles remote = new RemoteBundles(() -> settings, languages, folders, logger);

		translations = new DefaultTranslationService(
				new CatalogLayers(declared, remote, Configura.builder().format(Format.YAML).build(), folders),
				languages,
				new ServerPalette(() -> settings, remote, logger),
				new AdventureV5Format(),
				logger
		);
		translations.initialize();
	}

	private void write(String path, String text) throws Exception {
		Path file = dataPath.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, text);
	}

	private String plain(Message message, Locale language) {
		return PlainTextComponentSerializer.plainText().serialize(translations.render(message, language));
	}

	/**
	 * The English texts a part of Intercept declares, by key.
	 */
	private record DeclaredTexts(Map<String, String> texts) implements Source {
		@Override
		public @NotNull String getName() {
			return "declared";
		}

		@Override
		public @NotNull Content load() {
			Content.Builder content = Content.builder();
			texts.forEach((key, text) -> content.put(Locale.ENGLISH, key, text, "declared"));

			return content.build();
		}
	}
}
