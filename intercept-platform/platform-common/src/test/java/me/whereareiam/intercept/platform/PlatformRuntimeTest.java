package me.whereareiam.intercept.platform;

import me.whereareiam.intercept.InterceptAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformRuntimeTest {
	@TempDir
	Path dataPath;

	@Test
	void interceptStartsFromAnEmptyFolderAndStopsWithItsServer() {
		PlatformRuntime runtime = new PlatformRuntime(new TestPlatform(dataPath));

		assertTrue(runtime.start());
		assertEquals(Set.of(Locale.ENGLISH), InterceptAPI.get().languages().available());
		assertTrue(Files.exists(dataPath.resolve("settings.yml")));

		runtime.stop();
		assertEquals(Optional.empty(), InterceptAPI.find());
	}

	@Test
	void whatInterceptSaysItselfIsInItsCatalogFromTheStart() {
		PlatformRuntime runtime = new PlatformRuntime(new TestPlatform(dataPath));
		assertTrue(runtime.start());

		Component topic = GlobalTranslator.render(Component.translatable("intercept.topic.language"), Locale.ENGLISH);
		runtime.stop();

		assertEquals("Language", PlainTextComponentSerializer.plainText().serialize(topic));
	}

	@Test
	void aServerRunsOnWithoutAnInterceptThatCannotStart() throws Exception {
		Files.writeString(dataPath.resolve("persistence.yml"), "type: [");
		PlatformRuntime runtime = new PlatformRuntime(new TestPlatform(dataPath));

		assertFalse(runtime.start());
		assertEquals(Optional.empty(), InterceptAPI.find());

		runtime.stop();
	}
}
