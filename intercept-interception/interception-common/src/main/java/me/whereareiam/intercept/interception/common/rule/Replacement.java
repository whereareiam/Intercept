package me.whereareiam.intercept.interception.common.rule;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Optional;

/**
 * What of a message a rule's key replaces.
 */
@RequiredArgsConstructor
public enum Replacement {
	/**
	 * Every part the pattern matches.
	 */
	MATCH("match"),
	/**
	 * The whole message.
	 */
	WHOLE("whole");

	private final @NotNull String word;

	/**
	 * Finds what a rule file names.
	 *
	 * @param word the word, in any case
	 * @return what is replaced, or empty when the word means nothing
	 */
	static @NotNull Optional<Replacement> of(@NotNull String word) {
		return Arrays.stream(values())
				.filter(replacement -> replacement.word.equalsIgnoreCase(word))
				.findFirst();
	}
}
