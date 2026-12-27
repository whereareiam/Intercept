package me.whereareiam.intercept.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.MessageKind;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Kind;
import me.whereareiam.semantica.declaration.Topic;
import org.jetbrains.annotations.NotNull;

/**
 * What {@code /language} answers, {@code intercept.language.*}.
 */
@Topic("intercept.topic.language")
public interface LanguageMessages {
	/**
	 * Answers a player who chose a language.
	 *
	 * @param language the language's name, in that language
	 * @return the message
	 */
	@Kind(MessageKind.ANSWER)
	@Default("Your language was <good>changed</good> to <name>{language}</name>.")
	@NotNull Message chosen(@NotNull String language);

	/**
	 * Answers a player who went back to the language of their game.
	 *
	 * @return the message
	 */
	@Kind(MessageKind.ANSWER)
	@Default("You see messages in your client's language <good>again</good>.")
	@NotNull Message reset();

	/**
	 * Refuses a language the network does not have.
	 *
	 * @param language  what the player typed
	 * @param languages the languages there are, separated by commas
	 * @return the message
	 */
	@Kind(MessageKind.REFUSAL)
	@Default("The language <name>{language}</name> is <bad>not available</bad>. Choose one of: <name>{languages}</name>")
	@NotNull Message unavailable(@NotNull String language, @NotNull String languages);

	/**
	 * Refuses the console, which has no language to choose.
	 *
	 * @return the message
	 */
	@Kind(MessageKind.REFUSAL)
	@Default("The console <bad>can't</bad> choose a language for itself.")
	@NotNull Message playersOnly();
}
