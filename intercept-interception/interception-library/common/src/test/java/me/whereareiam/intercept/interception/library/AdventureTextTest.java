package me.whereareiam.intercept.interception.library;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.TranslationStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.text.MessageFormat;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdventureTextTest {
	private final TranslationStore.StringBased<MessageFormat> texts = TranslationStore.messageFormat(Key.key("intercept", "test"));

	@BeforeEach
	void register() {
		texts.register("ban.griefing", Locale.GERMAN, new MessageFormat("Zerstörung"));
		GlobalTranslator.translator().addSource(texts);
	}

	@AfterEach
	void unregister() {
		GlobalTranslator.translator().removeSource(texts);
	}

	@Test
	void keysLeftInATextAreRenderedInTheReceiversLanguageAndTheGamesOwnStay() {
		Component ban = Component.translatable("multiplayer.disconnect.banned.reason", Component.translatable("ban.griefing"));

		assertEquals(
				Component.translatable("multiplayer.disconnect.banned.reason", Component.text("Zerstörung")),
				AdventureText.KEYED.render(ban, Locale.GERMAN)
		);
	}

	@Test
	void aTextTheServerRenderedStaysAsItIs() {
		Component text = Component.translatable("ban.griefing");

		assertEquals(text, AdventureText.RENDERED.render(text, Locale.GERMAN));
	}
}
