package me.whereareiam.intercept.interception;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Key;
import com.google.inject.TypeLiteral;
import me.whereareiam.intercept.common.Intercept;
import me.whereareiam.intercept.interception.type.AdventureText;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.intercept.language.InMemoryLanguageService;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.lifecycle.TestHost;
import me.whereareiam.intercept.message.MessageService;
import me.whereareiam.intercept.message.RecordingMessageService;
import me.whereareiam.intercept.translation.PlainTranslationService;
import me.whereareiam.intercept.translation.TranslationService;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InterceptionConfigurationTest {
	@TempDir
	Path dataPath;

	@Test
	void theFileDecidesHowAMarkerLooks() throws Exception {
		Files.writeString(dataPath.resolve("interception.yml"), "chat:\n  marker: \"[t]\"\n");
		Injector injector = Guice.createInjector(
				new TestHost(dataPath),
				new InterceptionConfiguration(),
				binder -> binder.bind(LanguageService.class).toInstance(new InMemoryLanguageService(Locale.ENGLISH)),
				binder -> binder.bind(TranslationService.class).toInstance(new PlainTranslationService()),
				binder -> binder.bind(MessageService.class).toInstance(new RecordingMessageService())
		);
		injector.getInstance(Intercept.class).start();

		OutgoingMessages<Component> messages = injector.getInstance(Key.get(new TypeLiteral<OutgoingMessages<Component>>() {
		}));
		Component marker = Component.text("[t key=test.news]");
		Component message = messages.translate(Surface.CHAT, marker, AdventureText.RENDERED, Locale.GERMAN);

		assertEquals(Component.text("[de test.news]"), message);
	}
}
