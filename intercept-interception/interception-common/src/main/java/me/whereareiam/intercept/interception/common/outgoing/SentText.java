package me.whereareiam.intercept.interception.common.outgoing;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.TextForm;
import me.whereareiam.intercept.interception.type.Surface;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * A text on its way to one or more players, with what it became in each language. The first receiver of a language
 * does the work, the others take the result.
 *
 * <p>Threads that need the same work at the same moment each do it, and all but the first drop their result: a
 * thread that sends a packet never waits for another one, and no lock is held while a translator runs.</p>
 *
 * @param <T> the library's text
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
final class SentText<T> {
	private final Map<Locale, Optional<T>> translations = new ConcurrentHashMap<>();

	private final @Getter @NotNull Surface surface;
	private final @NotNull T text;
	private final @Getter @NotNull TextForm<T> form;
	// The game's texts can be changed after they were sent. The hash from then tells such a text from this one.
	private final int hash;
	private final @Getter long sentAt;

	private volatile Component original;

	/**
	 * Tells whether another receiver gets this text.
	 *
	 * @param surface where the other text is shown
	 * @param text    the other text
	 * @param form    how the other text is read and written
	 * @param hash    the other text's hash now
	 * @return whether both are the same text
	 */
	boolean matches(@NotNull Surface surface, @NotNull T text, @NotNull TextForm<T> form, int hash) {
		return this.hash == hash && this.surface == surface && this.form.equals(form) && this.text.equals(text);
	}

	/**
	 * Returns the text in Adventure, read on the first call.
	 *
	 * @return the text before any translation
	 */
	@NotNull Component read() {
		Component known = original;
		if (known != null) return known;

		Component read = form.read(text);
		original = read;

		return read;
	}

	/**
	 * Returns what the text became in a language, translated on the first call for it.
	 *
	 * @param language  the receiver's language
	 * @param translate translates the text; empty when nothing in it is translated
	 * @return the translated text, or empty to send the text as it is
	 */
	@NotNull Optional<T> translation(@NotNull Locale language, @NotNull Supplier<Optional<T>> translate) {
		Optional<T> known = translations.get(language);
		if (known != null) return known;

		Optional<T> translated = translate.get();
		Optional<T> first = translations.putIfAbsent(language, translated);

		return first == null ? translated : first;
	}
}
