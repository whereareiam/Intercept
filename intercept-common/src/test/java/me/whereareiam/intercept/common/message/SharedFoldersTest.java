package me.whereareiam.intercept.common.message;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.message.model.SharedChanges;
import me.whereareiam.intercept.message.model.SharedMessage;
import me.whereareiam.intercept.message.model.SharedRule;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SharedFoldersTest {
	private static final Instant NOW = Instant.parse("2026-11-08T12:00:00Z");

	@TempDir
	Path dataPath;

	private SharedFolders folders;

	@BeforeEach
	void open() {
		folders = new SharedFolders(
				Configura.builder().format(Format.YAML).build(),
				new Folders(dataPath),
				Logger.getAnonymousLogger()
		);
	}

	@Test
	void aRevisionWrittenToTheFoldersHasNothingPending() throws Exception {
		folders.write(revision(1, "<gold>Server</gold> » "), PendingChanges.NONE);

		assertTrue(folders.pending().isEmpty());
		assertTrue(Files.readString(dataPath.resolve("translations/en/server/format.yml")).contains("prefix"));
		assertEquals("pattern: \"x\"\n", Files.readString(dataPath.resolve("translations/rules/essentials.yml")));
	}

	@Test
	void anEditedMessageAndARemovedRuleArePending() throws Exception {
		folders.write(revision(1, "old"), PendingChanges.NONE);

		Files.writeString(dataPath.resolve("translations/en/server/format.yml"), "prefix: \"new\"\n");
		Files.writeString(dataPath.resolve("translations/en/essentials.yml"), "motd: \"Hello\"\n");
		Files.delete(dataPath.resolve("translations/rules/essentials.yml"));

		PendingChanges pending = folders.pending();
		assertEquals(
				Map.of(
						new SharedChanges.MessageKey(Locale.ENGLISH, "server.format.prefix"),
						new SharedContent.FileText("server/format.yml", "new"),
						new SharedChanges.MessageKey(Locale.ENGLISH, "essentials.motd"),
						new SharedContent.FileText("essentials.yml", "Hello")
				),
				pending.getMessages()
		);
		assertEquals(List.of("essentials.yml"), pending.getRemovedRules());
	}

	@Test
	void anotherServersRevisionKeepsTheUnpublishedChanges() throws Exception {
		folders.write(revision(1, "old"), PendingChanges.NONE);
		Files.writeString(dataPath.resolve("translations/en/essentials.yml"), "motd: \"Hello\"\n");

		folders.write(revision(2, "from another server"), folders.pending());

		PendingChanges pending = folders.pending();
		assertEquals(1, pending.getMessages().size());
		assertTrue(pending.getMessages().containsKey(new SharedChanges.MessageKey(Locale.ENGLISH, "essentials.motd")));
		assertTrue(Files.readString(dataPath.resolve("translations/en/server/format.yml")).contains("from another server"));
	}

	@Test
	void aMessageForEveryLanguageIsReadFromAndWrittenToAll() throws Exception {
		folders.write(revision(1, "old"), PendingChanges.NONE);
		Files.createDirectories(dataPath.resolve("translations/all"));
		Files.writeString(dataPath.resolve("translations/all/identica.yml"), """
				login:
				  failed: "{@server.format.prefix}{@game.account.login-failed}"
				""");

		PendingChanges pending = folders.pending();
		SharedChanges.MessageKey id = new SharedChanges.MessageKey(Locale.ROOT, "identica.login.failed");
		assertEquals("identica.yml", pending.getMessages().get(id).getFile());

		folders.write(revision(2, "old"), pending);
		assertTrue(Files.readString(dataPath.resolve("translations/all/identica.yml")).contains("game.account.login-failed"));
		assertEquals("all", SharedFolders.folder(Locale.ROOT));
	}

	@Test
	void writingARevisionLeavesThisServersOwnFilesAlone() throws Exception {
		Path local = dataPath.resolve("translations/local/en/server/format.yml");
		Files.createDirectories(local.getParent());
		Files.writeString(local, "prefix: \"Event » \"\n");

		folders.write(revision(1, "old"), PendingChanges.NONE);
		folders.write(revision(2, "new"), folders.pending());

		assertEquals("prefix: \"Event » \"\n", Files.readString(local));
		assertTrue(folders.pending().isEmpty());
	}

	@Test
	void aKeyIsWrittenRelativeToItsFile() {
		assertEquals("prefix", SharedFolders.relativeKey("server/format.yml", "server.format.prefix"));
		assertEquals("format.prefix", SharedFolders.relativeKey("server.yml", "server.format.prefix"));
		assertEquals("essentials.yml", SharedFolders.file("en", "essentials.motd"));
		assertEquals("server/format.yml", SharedFolders.file("en/server/format.yml", "server.format.prefix"));
	}

	private static SharedSnapshot revision(long revision, String prefix) {
		return new SharedSnapshot(
				revision,
				List.of(new SharedMessage(Locale.ENGLISH, "server.format.prefix", "server/format.yml", prefix, "Alice", NOW)),
				List.of(new SharedRule("essentials.yml", "pattern: \"x\"\n", "Alice", NOW))
		);
	}
}
