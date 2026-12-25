package me.whereareiam.intercept.adapter.command;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.message.TranslationService;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.UUID;

/**
 * Answers a command with one of Intercept's messages, behind what it is about, in the language its source sees.
 * Rendering here, rather than when the host sends it, keeps a reply right in the same tick a player changes their language.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class Replies {
	// The language the console is answered in.
	private static final Locale CONSOLE = Locale.ENGLISH;

	private final @NotNull LanguageService languages;
	private final @NotNull TranslationService translations;

	/**
	 * Sends a message to a command's source.
	 *
	 * @param source  who ran the command
	 * @param topic   what the message is about
	 * @param message the message, such as {@code intercept.language.chosen} with its arguments
	 */
	public void send(@NotNull CommandSource source, @NotNull Topic topic, @NotNull Message message) {
		UUID player = source.uniqueId();
		Locale language = player == null ? CONSOLE : languages.effective(player);

		Message answer = Message.of("intercept.answer")
				.with("topic", Message.of(topic.getKey()))
				.with("text", message);

		source.send(translations.render(answer, language));
	}

	/**
	 * What an answer is about, in a word its reader knows.
	 */
	@Getter
	@RequiredArgsConstructor
	public enum Topic {
		/**
		 * The language a player sees.
		 */
		LANGUAGE("intercept.topic.language"),
		/**
		 * The network's messages and rules.
		 */
		TRANSLATIONS("intercept.topic.translations");

		private final @NotNull String key;
	}
}
