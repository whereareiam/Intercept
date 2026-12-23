package me.whereareiam.intercept.interception;

import me.whereareiam.intercept.interception.type.Surface;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * What every packet library does with an outgoing system message: find the receiver's language and let the
 * {@link MessageInterceptor} translate the message. A failure leaves the message as it was, so neither a broken rule nor
 * a text the library cannot convert ever drops a message or keeps a player from being kicked.
 *
 * <p>The receiver only decides the language, so the players one message goes to share the work: its text is read once
 * and translated once per language. A change of the messages or rules in use starts over, so nobody gets a text from
 * before it.</p>
 *
 * @param <T> the library's text
 */
public interface OutgoingMessages<T> {
	/**
	 * Translates one outgoing message for one of its receivers.
	 *
	 * @param surface  where it is shown
	 * @param text     the message as the packet holds it
	 * @param form     how the library's text is read and written
	 * @param language the language the receiver sees, from {@link #language}
	 * @return the translated message, or {@code null} to send the message unchanged
	 */
	@Nullable T translate(@NotNull Surface surface, @NotNull T text, @NotNull TextForm<T> form, @NotNull Locale language);

	/**
	 * Returns the language a player sees.
	 *
	 * @param receiver the player, or {@code null} while the server does not know yet who is logging in
	 * @return the language the messages to this player are in
	 */
	@NotNull Locale language(@Nullable UUID receiver);
}
