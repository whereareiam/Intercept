package me.whereareiam.intercept.interception.common.outgoing;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import me.whereareiam.intercept.interception.MessageInterceptor;
import me.whereareiam.intercept.interception.OutgoingMessages;
import me.whereareiam.intercept.interception.TextForm;
import me.whereareiam.intercept.interception.type.Surface;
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
 * The outgoing messages of one packet library. The texts sent a moment ago are kept, where the receivers of one message
 * find each other.
 *
 * @param <T> the library's text
 */
@Singleton
public final class DefaultOutgoingMessages<T> implements OutgoingMessages<T> {
	private final MessageInterceptor interceptor;
	private final LanguageService languages;
	private final Logger logger;

	// Replaced as a whole when messages or rules change: a translation still under way ends in the one left behind.
	private volatile RecentTexts<T> recent;

	@Inject
	public DefaultOutgoingMessages(
			@NotNull MessageInterceptor interceptor,
			@NotNull LanguageService languages,
			@NotNull MessageService messages,
			@Named("intercept") @NotNull Logger logger
	) {
		this(interceptor, languages, messages, logger, System::nanoTime);
	}

	DefaultOutgoingMessages(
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

	@Override
	public @Nullable T translate(
			@NotNull Surface surface,
			@NotNull T text,
			@NotNull TextForm<T> form,
			@NotNull Locale language
	) {
		SentText<T> sent = recent.find(surface, text, form);
		return sent.translation(language, () -> translation(sent, language)).orElse(null);
	}

	@Override
	public @NotNull Locale language(@Nullable UUID receiver) {
		return receiver == null ? languages.defaultLanguage() : languages.effective(receiver);
	}

	private Optional<T> translation(SentText<T> sent, Locale language) {
		TextForm<T> form = sent.getForm();
		try {
			Component original = sent.read();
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
