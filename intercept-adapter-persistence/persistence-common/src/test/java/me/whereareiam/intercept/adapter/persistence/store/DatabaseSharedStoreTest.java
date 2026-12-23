package me.whereareiam.intercept.adapter.persistence.store;

import me.whereareiam.intercept.adapter.persistence.DefaultDatabaseService;
import me.whereareiam.intercept.adapter.persistence.testing.TestDatabase;
import me.whereareiam.intercept.exception.StoreException;
import me.whereareiam.intercept.message.model.SharedChanges;
import me.whereareiam.intercept.message.model.SharedMessage;
import me.whereareiam.intercept.message.model.SharedRule;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("database")
class DatabaseSharedStoreTest {
	private static final Instant NOW = Instant.parse("2026-11-08T12:00:00Z");

	@TempDir
	Path folder;

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.testing.TestDatabase#available")
	void aPublicationRaisesTheRevisionAndReplacesRows(TestDatabase kind) {
		DefaultDatabaseService database = kind.open(folder);
		try {
			DatabaseSharedStore store = new DatabaseSharedStore(database);
			assertEquals(0, store.revision());

			long first = store.apply(new SharedChanges(
					List.of(message("server.format.prefix", "A » "), message("essentials.motd", "Hi")),
					List.of(),
					List.of(new SharedRule("essentials.yml", "x: 1\n", "Alice", NOW)),
					List.of()
			));
			long second = store.apply(new SharedChanges(
					List.of(message("server.format.prefix", "B » ")),
					List.of(new SharedChanges.MessageKey(Locale.ENGLISH, "essentials.motd")),
					List.of(),
					List.of("essentials.yml")
			));

			SharedSnapshot snapshot = store.load();
			assertEquals(1, first);
			assertEquals(2, second);
			assertEquals(2, snapshot.getRevision());
			assertEquals(1, snapshot.getMessages().size());
			assertEquals("B » ", snapshot.getMessages().getFirst().getText());
			assertEquals(NOW, snapshot.getMessages().getFirst().getChangedAt());
			assertTrue(snapshot.getRules().isEmpty());
		} finally {
			database.shutdown();
		}
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.testing.TestDatabase#available")
	void aMessageForEveryLanguageKeepsItsLanguage(TestDatabase kind) {
		DefaultDatabaseService database = kind.open(folder);
		try {
			DatabaseSharedStore store = new DatabaseSharedStore(database);
			SharedMessage link = new SharedMessage(
					Locale.ROOT,
					"identica.login.failed",
					"identica.yml",
					"{@game.account.login-failed}",
					"Alice",
					NOW
			);

			store.apply(new SharedChanges(List.of(link), List.of(), List.of(), List.of()));

			assertEquals(Locale.ROOT, store.load().getMessages().getFirst().getLanguage());
		} finally {
			database.shutdown();
		}
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.testing.TestDatabase#available")
	void keysAndFilesThatDifferOnlyInCaseAreTwo(TestDatabase kind) {
		DefaultDatabaseService database = kind.open(folder);
		try {
			DatabaseSharedStore store = new DatabaseSharedStore(database);

			store.apply(new SharedChanges(
					List.of(message("shop.Buy", "Buy"), message("shop.buy", "buy")),
					List.of(),
					List.of(new SharedRule("Shop.yml", "x: 1\n", "Alice", NOW), new SharedRule("shop.yml", "x: 2\n", "Alice", NOW)),
					List.of()
			));
			store.apply(new SharedChanges(
					List.of(),
					List.of(new SharedChanges.MessageKey(Locale.ENGLISH, "shop.Buy")),
					List.of(),
					List.of("Shop.yml")
			));

			SharedSnapshot snapshot = store.load();
			assertEquals(List.of("shop.buy"), snapshot.getMessages().stream().map(SharedMessage::getKey).toList());
			assertEquals("buy", snapshot.getMessages().getFirst().getText());
			assertEquals(List.of("shop.yml"), snapshot.getRules().stream().map(SharedRule::getPath).toList());
			assertEquals("x: 2\n", snapshot.getRules().getFirst().getContent());
		} finally {
			database.shutdown();
		}
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.testing.TestDatabase#available")
	void aLongTextAndALongRuleFileAreStoredWhole(TestDatabase kind) {
		DefaultDatabaseService database = kind.open(folder);
		try {
			DatabaseSharedStore store = new DatabaseSharedStore(database);
			String text = "Ä long text. ".repeat(10_000);
			String content = "# A long rule file\n".repeat(10_000);

			store.apply(new SharedChanges(
					List.of(message("shop.terms", text)),
					List.of(),
					List.of(new SharedRule("shop.yml", content, "Alice", NOW)),
					List.of()
			));

			SharedSnapshot snapshot = store.load();
			assertEquals(text, snapshot.getMessages().getFirst().getText());
			assertEquals(content, snapshot.getRules().getFirst().getContent());
		} finally {
			database.shutdown();
		}
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.testing.TestDatabase#available")
	void emptyChangesLeaveTheRevision(TestDatabase kind) {
		DefaultDatabaseService database = kind.open(folder);
		try {
			DatabaseSharedStore store = new DatabaseSharedStore(database);

			assertEquals(0, store.apply(new SharedChanges(List.of(), List.of(), List.of(), List.of())));
		} finally {
			database.shutdown();
		}
	}

	@Test
	void aDatabaseThatIsGoneIsAStoreThatFails() {
		DefaultDatabaseService database = TestDatabase.H2.open(folder);
		DatabaseSharedStore store = new DatabaseSharedStore(database);
		database.jdbi().useHandle(handle -> handle.execute("DROP TABLE intercept_shared_message"));

		try {
			StoreException failure = assertThrows(StoreException.class, store::load);

			assertTrue(failure.getMessage().startsWith("Cannot read the shared messages: "), failure.getMessage());
			assertEquals(0, store.revision());
		} finally {
			database.shutdown();
		}
	}

	private static SharedMessage message(String key, String text) {
		return new SharedMessage(Locale.ENGLISH, key, key.substring(0, key.indexOf('.')) + ".yml", text, "Alice", NOW);
	}
}
