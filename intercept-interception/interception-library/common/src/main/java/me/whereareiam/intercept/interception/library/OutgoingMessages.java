package me.whereareiam.intercept.interception.library;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import me.whereareiam.intercept.interception.MessageInterceptor;
import me.whereareiam.intercept.interception.Surface;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.message.MessageService;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * What every packet library does with an outgoing system message: find the receiver's language and let the
 * interceptor translate the message. A failure leaves the message as it was, so neither a broken rule nor a text the
 * library cannot convert ever drops a message or keeps a player from being kicked.
 *
 * <p>The receiver only decides the language, so the players one message goes to share the work: its text is read once
 * and translated once per language. A change of the messages or rules in use starts over, so nobody gets a text from
 * before it.</p>
 *
 * @param <T> the library's text
 */
@Singleton
public final class OutgoingMessages<T> {
	private final MessageInterceptor interceptor;
	private final LanguageService languages;
	private final Logger logger;

	// Replaced as a whole when messages or rules change: a translation still under way ends in the one left behind.
	private volatile RecentTexts<T> recent;

	@Inject
	public OutgoingMessages(
			@NotNull MessageInterceptor interceptor,
			@NotNull LanguageService languages,
			@NotNull MessageService messages,
			@Named("intercept") @NotNull Logger logger
	) {
		this(interceptor, languages, messages, logger, System::nanoTime);
	}

	OutgoingMessages(
			@NotNull MessageInterceptor interceptor,
			@NotNull LanguageService languages,
			@NotNull MessageService messages,
			@NotNull Logger logger,
			@NotNull LongSupplier clock
	) {
		this.interceptor = interceptor;
		this.languages = languages;
		this.logger = logger;
		this.recent = new RecentTexts<>(clock);
		messages.onChange(() -> recent = new RecentTexts<>(clock));
	}

	/**
	 * Translates one outgoing message for one of its receivers.
	 *
	 * @param surface  where it is shown
	 * @param text     the message as the packet holds it
	 * @param form     how the library's text is read and written
	 * @param language the language the receiver sees, from {@link #language(UUID, Locale)}
	 * @return the translated message, or {@code null} to send the message unchanged
	 */
	public @Nullable T translate(
			@NotNull Surface surface,
			@NotNull T text,
			@NotNull TextForm<T> form,
			@NotNull Locale language
	) {
		SentText<T> sent = recent.find(surface, text);
		return sent.translation(language, () -> translation(sent, form, language)).orElse(null);
	}

	/**
	 * Returns the language a player sees.
	 *
	 * @param receiver the player, or {@code null} before the connection has a profile
	 * @param client   the language the player's client reports
	 * @return the chosen language, or the client's
	 */
	public @NotNull Locale language(@Nullable UUID receiver, @NotNull Locale client) {
		return receiver == null ? client : languages.effective(receiver, client);
	}

	private Optional<T> translation(SentText<T> sent, TextForm<T> form, Locale language) {
		try {
			Component original = sent.read(form);
			Component rendered = form.render(original, language);
			Component intercepted = intercept(sent.getSurface(), rendered, language);
			Component result = intercepted == null ? rendered : intercepted;

			return result.equals(original) ? Optional.empty() : Optional.of(form.write(result));
		} catch (RuntimeException failure) {
			report(sent.getSurface(), failure);
			return Optional.empty();
		}
	}

	// A broken rule costs its own translation only: the keys the server left in the message are rendered all the same.
	private @Nullable Component intercept(Surface surface, Component message, Locale language) {
		try {
			return interceptor.intercept(surface, message, language);
		} catch (RuntimeException failure) {
			report(surface, failure);
			return null;
		}
	}

	private void report(Surface surface, RuntimeException failure) {
		logger.log(Level.WARNING, "Cannot translate a " + surface + " message; sending it unchanged", failure);
	}
}
