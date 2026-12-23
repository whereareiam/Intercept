package me.whereareiam.intercept.adapter.persistence;

import com.google.inject.Guice;
import com.google.inject.Injector;
import me.whereareiam.intercept.common.Intercept;
import me.whereareiam.intercept.language.LanguageStore;
import me.whereareiam.intercept.language.model.StoredLanguages;
import me.whereareiam.intercept.lifecycle.TestHost;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenceConfigurationTest {
	@TempDir
	Path dataPath;

	@Test
	void whatIsStoredIsThereAfterARestart() {
		UUID player = UUID.randomUUID();

		run(languages -> languages.saveChoice(player, Locale.GERMAN));

		run(languages -> assertEquals(new StoredLanguages(Locale.GERMAN, null), languages.find(player)));
		assertTrue(Files.exists(dataPath.resolve("intercept.db")));
	}

	private void run(Consumer<LanguageStore> use) {
		Injector injector = Guice.createInjector(new TestHost(dataPath), new PersistenceConfiguration());
		Intercept intercept = injector.getInstance(Intercept.class);
		intercept.start();

		try {
			use.accept(injector.getInstance(LanguageStore.class));
		} finally {
			intercept.stop();
		}
	}
}
