package me.whereareiam.intercept.interception.library;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * How the text a packet library finds in its packets becomes Adventure's, and back. {@link OutgoingMessages} takes each
 * step as rarely as it can: a text is read once for all its receivers, and rendered and written once per language. A
 * step that cannot be taken throws an unchecked exception, and the message is sent as it was.
 *
 * <p>Receivers share a text only in equal forms, so forms that are made for each receiver compare by value.</p>
 *
 * @param <T> the library's text
 */
public interface TextForm<T> {
	/**
	 * Reads a text as Adventure's.
	 *
	 * @param text the text in a packet
	 * @return the same text in Adventure
	 */
	@NotNull Component read(@NotNull T text);

	/**
	 * Renders the keys the server left in a text.
	 *
	 * @param text     the text in Adventure
	 * @param language the language to render in
	 * @return the rendered text; the text itself where the server sends its keys rendered
	 */
	@NotNull Component render(@NotNull Component text, @NotNull Locale language);

	/**
	 * Writes a translated text for a packet.
	 *
	 * @param text the text in Adventure
	 * @return the same text in the library's form
	 */
	@NotNull T write(@NotNull Component text);
}
