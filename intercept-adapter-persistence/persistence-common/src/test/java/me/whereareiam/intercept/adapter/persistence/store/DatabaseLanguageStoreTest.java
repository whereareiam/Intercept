package me.whereareiam.intercept.adapter.persistence.store;

import me.whereareiam.intercept.adapter.persistence.DefaultDatabaseService;
import me.whereareiam.intercept.adapter.persistence.testing.TestDatabase;
import me.whereareiam.intercept.language.model.StoredLanguages;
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
	@MethodSource("me.whereareiam.intercept.adapter.persistence.testing.TestDatabase#available")
	void aChoiceIsStoredReplacedAndRemoved(TestDatabase kind) {
		inStore(kind, store -> {
			store.saveChoice(ALICE, Locale.GERMAN);
			store.saveChoice(ALICE, BRAZILIAN);
			assertEquals(new StoredLanguages(BRAZILIAN, null), store.find(ALICE));

			store.deleteChoice(ALICE);
			assertEquals(StoredLanguages.NONE, store.find(ALICE));
		});
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.testing.TestDatabase#available")
	void aReportedLanguageIsStoredAndReplaced(TestDatabase kind) {
		inStore(kind, store -> {
			store.saveReported(ALICE, Locale.GERMANY);
			store.saveReported(ALICE, BRAZILIAN);
			assertEquals(new StoredLanguages(null, BRAZILIAN), store.find(ALICE));

			store.saveReported(ALICE, Locale.ROOT);
			assertEquals(new StoredLanguages(null, Locale.ROOT), store.find(ALICE));
		});
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.testing.TestDatabase#available")
	void oneLanguageIsStoredWithoutTouchingTheOther(TestDatabase kind) {
		inStore(kind, store -> {
			store.saveChoice(ALICE, Locale.GERMAN);
			store.saveReported(ALICE, Locale.US);
			assertEquals(new StoredLanguages(Locale.GERMAN, Locale.US), store.find(ALICE));

			store.saveChoice(ALICE, BRAZILIAN);
			assertEquals(new StoredLanguages(BRAZILIAN, Locale.US), store.find(ALICE));

			store.deleteChoice(ALICE);
			assertEquals(new StoredLanguages(null, Locale.US), store.find(ALICE));
		});
	}

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.testing.TestDatabase#available")
	void nothingIsStoredOfAPlayerWhoWasNeverHere(TestDatabase kind) {
		inStore(kind, store -> {
			store.deleteChoice(ALICE);

			assertEquals(StoredLanguages.NONE, store.find(ALICE));
		});
	}

	private void inStore(TestDatabase kind, Consumer<DatabaseLanguageStore> test) {
		DefaultDatabaseService database = kind.open(folder);
		try {
			test.accept(new DatabaseLanguageStore(database));
		} finally {
			database.shutdown();
		}
	}
}
