package me.whereareiam.intercept.adapter.command;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.adapter.command.message.InterceptMessages;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.message.TranslationService;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Answers a command with one of {@link InterceptMessages}, behind what it is about, in the language its source sees.
 * Rendering here, rather than when the host sends it, keeps a reply right in the same tick a player changes their language.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class Replies {
	// The language the console is answered in.
	private static final Locale CONSOLE = Locale.ENGLISH;

	private final @NotNull LanguageService languages;
	private final @NotNull TranslationService translations;
	private final @NotNull InterceptMessages texts;

	/**
	 * Sends a message to a command's source.
	 *
	 * @param source  who ran the command
	 * @param message the message, which names its topic
	 */
	public void send(@NotNull CommandSource source, @NotNull Message message) {
		UUID player = source.uniqueId();
		Locale language = player == null ? CONSOLE : languages.effective(player);

		String topic = Objects.requireNonNull(message.getTopic(), () -> message.getKey() + " names no topic");

		source.send(translations.render(texts.answer(Message.of(topic), message), language));
	}
}
