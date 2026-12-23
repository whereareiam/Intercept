package me.whereareiam.intercept.interception.common;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Goes through the texts of a message. What the server writes itself reads as one text. A key it leaves to the
 * player's game, such as the game's own {@code multiplayer.disconnect.banned.reason}, shows only its name here: the game
 * puts the arguments into the sentence, so on the server each argument is a text of its own.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class MessageTexts {
	/**
	 * Translates a message as one text, or else each argument of its keys.
	 *
	 * @param message   the message
	 * @param translate translates one text, and returns {@code null} when nothing in it is translated
	 * @return the translated message, or {@code null} when none of its texts is translated
	 */
	static @Nullable Component translate(@NotNull Component message, @NotNull UnaryOperator<Component> translate) {
		Component translated = translate.apply(message);
		return translated == null ? translateArguments(message, translate) : translated;
	}

	private static @Nullable Component translateArguments(Component message, UnaryOperator<Component> translate) {
		List<Component> children = replace(message.children(), child -> translateArguments(child, translate));
		List<TranslationArgument> arguments = message instanceof TranslatableComponent key
				? replace(key.arguments(), argument -> translateArgument(argument, translate))
				: null;
		if (children == null && arguments == null) return null;

		Component translated = arguments == null ? message : ((TranslatableComponent) message).arguments(arguments);

		return children == null ? translated : translated.children(children);
	}

	private static @Nullable TranslationArgument translateArgument(TranslationArgument argument, UnaryOperator<Component> translate) {
		if (!(argument.value() instanceof Component text)) return null;

		Component translated = translate(text, translate);
		return translated == null ? null : TranslationArgument.component(translated);
	}

	// Null when every part stays as it is.
	private static <T> @Nullable List<T> replace(List<T> parts, UnaryOperator<T> translate) {
		List<T> replaced = null;
		for (int index = 0; index < parts.size(); index++) {
			T translated = translate.apply(parts.get(index));
			if (translated == null) continue;

			if (replaced == null) replaced = new ArrayList<>(parts);
			replaced.set(index, translated);
		}

		return replaced;
	}
}
