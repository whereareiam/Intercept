package me.whereareiam.intercept.adapter.persistence.store;

import me.whereareiam.intercept.adapter.persistence.DefaultDatabaseService;
import me.whereareiam.intercept.adapter.persistence.TestDatabases;
import me.whereareiam.intercept.persistence.LanguageStore.Stored;
import me.whereareiam.intercept.persistence.database.type.DatabaseType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("database")
class DatabaseLanguageStoreTest {
	private static final UUID ALICE = UUID.fromString("10920508-d5d8-3eed-93d2-92f193afe7d7");
	private static final Locale BRAZILIAN = Locale.forLanguageTag("pt-BR");

	@TempDir
	Path folder;

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.TestDatabases#types")
	void aChoiceIsStoredReplacedAndRemoved(DatabaseType type) {
		inStore(type, store -> {
			store.saveChoice(ALICE, Locale.GERMAN);
			store.saveChoice(ALICE, BRAZILIAN);
			assertEquals(new Stored(BRAZILIAN, null), store.find(ALICE));

			store.deleteChoice(ALICE);
			assertEquals(Stored.NOTHING, store.find(ALICE));
		});
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.TestDatabases#types")
	void aReportedLanguageIsStoredAndReplaced(DatabaseType type) {
		inStore(type, store -> {
			store.saveReported(ALICE, Locale.GERMANY);
			store.saveReported(ALICE, BRAZILIAN);

			assertEquals(new Stored(null, BRAZILIAN), store.find(ALICE));
		});
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.TestDatabases#types")
	void oneLanguageIsStoredWithoutTouchingTheOther(DatabaseType type) {
		inStore(type, store -> {
			store.saveChoice(ALICE, Locale.GERMAN);
			store.saveReported(ALICE, Locale.US);
			assertEquals(new Stored(Locale.GERMAN, Locale.US), store.find(ALICE));

			store.saveChoice(ALICE, BRAZILIAN);
			assertEquals(new Stored(BRAZILIAN, Locale.US), store.find(ALICE));

			store.deleteChoice(ALICE);
			assertEquals(new Stored(null, Locale.US), store.find(ALICE));
		});
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.TestDatabases#types")
	void nothingIsStoredOfAPlayerWhoWasNeverHere(DatabaseType type) {
		inStore(type, store -> {
			store.deleteChoice(ALICE);

			assertEquals(Stored.NOTHING, store.find(ALICE));
		});
	}

	private void inStore(DatabaseType type, Consumer<DatabaseLanguageStore> test) {
		DefaultDatabaseService database = TestDatabases.open(type, folder);
		try {
			test.accept(new DatabaseLanguageStore(database));
		} finally {
			database.shutdown();
		}
	}
}
