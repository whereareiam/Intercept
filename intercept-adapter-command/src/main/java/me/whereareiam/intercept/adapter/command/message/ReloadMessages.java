package me.whereareiam.intercept.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.MessageKind;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Kind;
import me.whereareiam.semantica.declaration.Topic;
import org.jetbrains.annotations.NotNull;

/**
 * What {@code /intercept reload} answers, {@code intercept.reload.*}.
 */
@Topic("intercept.topic.translations")
@Kind(MessageKind.ANSWER)
public interface ReloadMessages {
	/**
	 * Tells that this server reloaded.
	 *
	 * @return the message
	 */
	@Default("Messages and rules are <good>reloaded</good>.")
	@NotNull Message done();

	/**
	 * Tells that this server reloaded and that the others were asked to.
	 *
	 * @return the message
	 */
	@Default("Messages and rules are <good>reloaded</good>, and every other server was asked to reload.")
	@NotNull Message everywhere();
}
