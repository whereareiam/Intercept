package me.whereareiam.intercept.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * Every text Intercept says itself, {@code intercept.*}: what its commands answer. The English declared here travels in
 * the jar ({@code META-INF/semantica/en/intercept.json}). The catalog reads it from there as its lowest layer, and a
 * network that keeps the texts of its plugins in one place takes it from there too.
 */
@Messages("intercept")
public interface InterceptMessages {
	/**
	 * Returns an answer as its reader sees it: what it is about, then its text.
	 *
	 * @param topic what the answer is about, one of {@link #topic()}
	 * @param text  the answer
	 * @return the message
	 */
	@Default("<topic>{topic}</topic> <bar>|</bar> <text>{text}</text>")
	@NotNull Message answer(@NotNull Message topic, @NotNull Message text);

	/**
	 * Returns what the answers are about.
	 *
	 * @return the texts, {@code intercept.topic.*}
	 */
	@NotNull TopicMessages topic();

	/**
	 * Returns what {@code /language} answers.
	 *
	 * @return the texts, {@code intercept.language.*}
	 */
	@NotNull LanguageMessages language();

	/**
	 * Returns what {@code /intercept publish} answers.
	 *
	 * @return the texts, {@code intercept.publish.*}
	 */
	@NotNull PublishMessages publish();

	/**
	 * Returns what {@code /intercept reload} answers.
	 *
	 * @return the texts, {@code intercept.reload.*}
	 */
	@NotNull ReloadMessages reload();
}
