package me.whereareiam.intercept.platform.neoforge;

import me.whereareiam.semantica.source.file.ClasspathSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.util.List;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Reads the finished mod, whose jar the build names.
 */
class NeoForgeInterceptTest {
	@Test
	void theModCarriesInterceptsOwnTextsAndNoneOfItsLibraries() throws IOException {
		try (JarFile mod = new JarFile(System.getProperty("intercept.test.mod"))) {
			List<String> texts = mod.stream()
					.filter(entry -> !entry.isDirectory())
					.map(ZipEntry::getName)
					.filter(name -> name.startsWith(ClasspathSource.FOLDER))
					.toList();

			assertEquals(List.of(ClasspathSource.FOLDER + "en/intercept.json"), texts);
		}
	}

	/**
	 * Java refuses to start a server on which two modules hold one package, so a driver in the mod itself would clash
	 * with every other mod that brings the same one.
	 */
	@ParameterizedTest
	@CsvSource({
			"sqlite-jdbc, org/sqlite/",
			"h2, org/h2/",
			"mariadb-java-client, org/mariadb/",
			"postgresql, org/postgresql/"
	})
	void theModNestsADatabaseDriverInsteadOfHoldingItsClasses(String driver, String folder) throws IOException {
		try (JarFile mod = new JarFile(System.getProperty("intercept.test.mod"))) {
			List<String> names = mod.stream().map(ZipEntry::getName).toList();

			assertEquals(List.of(), names.stream().filter(name -> name.contains(folder)).toList());
			assertEquals(1, names.stream().filter(name -> name.matches("META-INF/jarjar/" + driver + "-\\d.*\\.jar")).count());
			assertNull(mod.getEntry("META-INF/services/java.sql.Driver"));
		}
	}
}
