package me.whereareiam.intercept.interception.common;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MessageTextsTest {
	@Test
	void anArgumentIsATextOfItsOwn() {
		Component message = Component.translatable("banned", Component.text("griefing"), Component.text("Alice"));

		assertEquals(
				Component.translatable("banned", Component.text("translated"), Component.text("Alice")),
				translate(message, "griefing")
		);
	}

	@Test
	void argumentsAreFoundInsideOtherTextsAndArguments() {
		Component message = Component.text("Server: ")
				.append(Component.text("first"))
				.append(Component.translatable("outer", Component.translatable("inner", Component.text("griefing"))));

		assertEquals(
				Component.text("Server: ")
						.append(Component.text("first"))
						.append(Component.translatable("outer", Component.translatable("inner", Component.text("translated")))),
				translate(message, "griefing")
		);
	}

	@Test
	void theArgumentsStayWhenTheMessageItselfIsTranslated() {
		List<Component> asked = new ArrayList<>();
		Component message = Component.translatable("banned", Component.text("griefing"));

		Component result = MessageTexts.translate(message, text -> {
			asked.add(text);
			return Component.text("translated");
		});

		assertEquals(Component.text("translated"), result);
		assertEquals(List.of(message), asked);
	}

	@Test
	void aMessageWithNothingToTranslateIsNone() {
		assertNull(translate(Component.translatable("banned", Component.text("griefing"), Component.text("Alice")), "flying"));
	}

	private static Component translate(Component message, String content) {
		return MessageTexts.translate(
				message,
				text -> text instanceof TextComponent plain && plain.content().equals(content) ? Component.text("translated") : null
		);
	}
}
