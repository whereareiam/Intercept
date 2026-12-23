package me.whereareiam.intercept.interception.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Optional;

/**
 * Where a system message is shown. Player chat is never a surface: it is signed by its sender and passes untouched.
 */
@Getter
@RequiredArgsConstructor
public enum Surface {
	/**
	 * A system message in chat.
	 */
	CHAT("chat"),
	/**
	 * The line above the hotbar.
	 */
	ACTION_BAR("action-bar"),
	/**
	 * The reason shown when a player is kicked or their login is refused.
	 */
	KICK("kick");

	/**
	 * The word a rule file uses for the surface.
	 */
	private final @NotNull String word;

	/**
	 * Finds the surface a rule file names.
	 *
	 * @param word its word in any case, with {@code -} or {@code _} between two words
	 * @return the surface, or empty when none has this word
	 */
	public static @NotNull Optional<Surface> of(@NotNull String word) {
		String hyphenated = word.replace('_', '-');

		return Arrays.stream(values())
				.filter(surface -> surface.word.equalsIgnoreCase(hyphenated))
				.findFirst();
	}
}
