package me.whereareiam.intercept.platform.neoforge;

import me.whereareiam.semantica.source.file.ClasspathSource;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
