package me.whereareiam.intercept.common.message;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.common.translation.DefaultTranslationService;
import me.whereareiam.intercept.model.config.Settings;
import me.whereareiam.intercept.model.shared.SharedSnapshot;
import me.whereareiam.intercept.persistence.SharedStore;
import me.whereareiam.intercept.platform.format.AdventureV5Format;
import me.whereareiam.intercept.replication.ReplicationService;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultMessageServiceTest {
	@TempDir
	Path dataPath;

	@Mock
	private SharedStore store;
	@Mock
	private ReplicationService replication;

	// The text in use at each change. The thread that watches the folder adds to it too.
	private final List<String> heard = new CopyOnWriteArrayList<>();

	private DefaultTranslationService translations;
	private DefaultMessageService messages;

	@BeforeEach
	void start() throws Exception {
		write("translations/local/en/test.yml", "news: \"Old news\"\n");
		when(store.load()).thenReturn(SharedSnapshot.EMPTY);

		Configura configura = Configura.builder().format(Format.YAML).build();
		Folders folders = new Folders(dataPath);
		Logger logger = Logger.getAnonymousLogger();
		translations = new DefaultTranslationService(Settings::new, configura, folders, logger, new AdventureV5Format());
		messages = new DefaultMessageService(store, replication, translations, Settings::new, configura, folders, logger);

		translations.initialize();
		messages.initialize();
		messages.onChange(() -> heard.add(news()));
	}

	@AfterEach
	void stop() {
		messages.shutdown();
		translations.shutdown();
	}

	@Test
	void aReloadIsHeardOnceItsTextsAreInUse() throws Exception {
		write("translations/local/en/test.yml", "news: \"New news\"\n");

		messages.reload();

		assertEquals("New news", heard.getLast());
	}

	@Test
	void aChangeOfTheCatalogAloneIsHeard() throws Exception {
		write("translations/local/en/test.yml", "news: \"New news\"\n");

		translations.reload();

		assertEquals("New news", heard.getLast());
	}

	@Test
	void aReloadIsHeardOnceItsRulesAreInUse() throws Exception {
		List<Integer> ruleFiles = new CopyOnWriteArrayList<>();
		messages.onChange(() -> ruleFiles.add(messages.rules().size()));
		write("translations/local/rules/test.yml", "restart:\n  pattern: \"x\"\n  key: test.restart\n");

		messages.reload();

		assertEquals(1, ruleFiles.getLast());
	}

	private String news() {
		return PlainTextComponentSerializer.plainText().serialize(translations.render(Message.of("test.news"), Locale.ENGLISH));
	}

	private void write(String path, String text) throws Exception {
		Path file = dataPath.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, text);
	}
}
