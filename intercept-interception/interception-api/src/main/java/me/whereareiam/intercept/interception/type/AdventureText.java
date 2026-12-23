package me.whereareiam.intercept.interception.type;

import me.whereareiam.intercept.interception.TextForm;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.translation.GlobalTranslator;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * A text that is Adventure's already, as on Paper and Velocity. The forms differ in who renders its keys.
 */
public enum AdventureText implements TextForm<Component> {
	/**
	 * The server rendered the keys before it sent the text, in the language of the player who receives it.
	 */
	RENDERED {
		@Override
		public @NotNull Component render(@NotNull Component text, @NotNull Locale language) {
			return text;
		}
	},
	/**
	 * The server left the keys in the text, as Paper does while a player logs in, or would render them in its own
	 * language, as Velocity does then. They are rendered here, through the global translator.
	 */
	KEYED {
		@Override
		public @NotNull Component render(@NotNull Component text, @NotNull Locale language) {
			return GlobalTranslator.render(text, language);
		}
	};

	@Override
	public @NotNull Component read(@NotNull Component text) {
		return text;
	}

	@Override
	public @NotNull Component write(@NotNull Component text) {
		return text;
	}
}
