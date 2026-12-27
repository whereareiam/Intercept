package me.whereareiam.intercept.common.message;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.common.language.ConfiguredLanguages;
import me.whereareiam.intercept.common.translation.BundleServer;
import me.whereareiam.intercept.common.translation.CatalogLayers;
import me.whereareiam.intercept.common.translation.DefaultTranslationService;
import me.whereareiam.intercept.common.translation.RemoteBundles;
import me.whereareiam.intercept.common.translation.ServerPalette;
import me.whereareiam.intercept.config.Settings;
import me.whereareiam.intercept.message.InMemorySharedStore;
import me.whereareiam.intercept.message.model.PublishResult;
import me.whereareiam.intercept.message.model.SharedChanges;
import me.whereareiam.intercept.message.model.SharedMessage;
import me.whereareiam.intercept.platform.format.AdventureV5Format;
import me.whereareiam.intercept.replication.RecordingReplicationService;
import me.whereareiam.intercept.replication.model.RevisionPublished;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultMessageServiceTest {
	private static final String RESTART_RULE = "restart:\n  pattern: \"x\"\n  key: test.restart\n";
	private static final SharedChanges RAIN = new SharedChanges(
			List.of(new SharedMessage(Locale.ENGLISH, "test.weather", "test.yml", "Rain", "Bob", Instant.EPOCH)),
			List.of(),
			List.of(),
			List.of()
	);

	@TempDir
	Path dataPath;

	private final InMemorySharedStore store = new InMemorySharedStore();
	private final RecordingReplicationService replication = new RecordingReplicationService();
	// The text in use at each change. The thread that watches the folder adds to it too.
	private final List<String> heard = new CopyOnWriteArrayList<>();

	private BundleServer server;
	private DefaultTranslationService translations;
	private DefaultMessageService messages;

	@BeforeEach
	void start() throws Exception {
		write("translations/local/en/test.yml", "news: \"Old news\"\n");
		server = new BundleServer(Map.of(Locale.ENGLISH, Map.of("test.weather", "Sun")));

		Settings settings = new Settings();
		settings.setRemote(server.settings());

		Configura configura = Configura.builder().format(Format.YAML).build();
		Folders folders = new Folders(dataPath);
		Logger logger = Logger.getAnonymousLogger();
		ConfiguredLanguages languages = new ConfiguredLanguages(() -> settings);
		RemoteBundles remote = new RemoteBundles(() -> settings, languages, folders, logger);

		translations = new DefaultTranslationService(
				new CatalogLayers(Set.of(), remote, configura, folders),
				languages,
				new ServerPalette(() -> settings, remote, logger),
				new AdventureV5Format(),
				logger
		);
		messages = new DefaultMessageService(
				store,
				replication,
				translations,
				remote,
				new SharedFolders(configura, folders, logger),
				new RuleFiles(folders)
		);

		translations.initialize();
		messages.initialize();
		messages.onChange(() -> heard.add(text("test.news")));
	}

	@AfterEach
	void stop() {
		messages.shutdown();
		translations.shutdown();
		server.close();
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
		write("translations/local/rules/test.yml", RESTART_RULE);

		messages.reload();

		assertEquals(1, ruleFiles.getLast());
	}

	@Test
	void aPublicationIsStoredInUseAndAnnounced() throws Exception {
		write("translations/en/test.yml", "weather: \"Rain\"\n");
		write("translations/rules/test.yml", RESTART_RULE);

		assertEquals(new PublishResult(1, 1, 0, 1), messages.publish("Alice"));

		assertEquals("Alice", store.load().getMessages().getFirst().getAuthor());
		assertEquals("Rain", text("test.weather"));
		assertEquals(1, messages.rules().size());
		assertEquals(List.of(new RevisionPublished(1)), replication.getPublished());
	}

	@Test
	void publishingNothingAnnouncesNothing() {
		assertEquals(new PublishResult(0, 0, 0, 0), messages.publish("Alice"));

		assertEquals(List.of(), replication.getPublished());
	}

	@Test
	void aMessageSetBackToItsRemoteTextIsNoLongerShared() throws Exception {
		write("translations/en/test.yml", "weather: \"Rain\"\n");
		messages.publish("Alice");

		write("translations/en/test.yml", "weather: \"Sun\"\n");

		assertEquals(new PublishResult(2, 0, 1, 0), messages.publish("Alice"));
		assertEquals(List.of(), store.load().getMessages());
		assertEquals("Sun", text("test.weather"));
	}

	@Test
	void aRevisionAnotherInstanceAnnouncesIsTakenUp() {
		store.apply(RAIN);

		replication.receive(new RevisionPublished(1));

		assertEquals(1, messages.revision());
		assertEquals("Rain", text("test.weather"));
	}

	@Test
	void aRuleFileThatCannotBeReadHoldsBackOnlyTheRules() throws Exception {
		write("translations/local/rules/test.yml", RESTART_RULE);
		messages.reload();
		// An umlaut as an editor on Windows may write it, which is no UTF-8.
		Files.write(dataPath.resolve("translations/local/rules/test.yml"), new byte[]{(byte) 0xFC});
		store.apply(RAIN);

		assertThrows(UncheckedIOException.class, () -> replication.receive(new RevisionPublished(1)));

		assertEquals(1, messages.revision());
		assertEquals("Rain", text("test.weather"));
		assertEquals(RESTART_RULE, messages.rules().getFirst().getContent());
	}

	private String text(String key) {
		return PlainTextComponentSerializer.plainText().serialize(translations.render(Message.of(key), Locale.ENGLISH));
	}

	private void write(String path, String text) throws Exception {
		Path file = dataPath.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, text);
	}
}
