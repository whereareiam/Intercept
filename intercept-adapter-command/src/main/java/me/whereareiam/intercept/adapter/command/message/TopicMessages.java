package me.whereareiam.intercept.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import org.jetbrains.annotations.NotNull;

/**
 * What an answer is about, in a word its reader knows, {@code intercept.topic.*}.
 */
public interface TopicMessages {
	/**
	 * Returns the topic of the language a player sees.
	 *
	 * @return the message
	 */
	@Default("Language")
	@NotNull Message language();

	/**
	 * Returns the topic of the network's messages and rules.
	 *
	 * @return the message
	 */
	@Default("Translations")
	@NotNull Message translations();
}
