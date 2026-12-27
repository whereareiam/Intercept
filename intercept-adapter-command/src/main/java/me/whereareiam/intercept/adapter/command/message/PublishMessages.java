package me.whereareiam.intercept.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.MessageKind;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Kind;
import me.whereareiam.semantica.declaration.Topic;
import org.jetbrains.annotations.NotNull;

/**
 * What {@code /intercept publish} answers, {@code intercept.publish.*}.
 */
@Topic("intercept.topic.translations")
public interface PublishMessages {
	/**
	 * Tells what a publication changed.
	 *
	 * @param revision the revision the network uses now
	 * @param changed  how many messages were added or changed
	 * @param removed  how many messages were removed
	 * @param rules    how many rule files were added, changed or removed
	 * @return the message
	 */
	@Kind(MessageKind.ANSWER)
	@Default("Revision <number>{revision}</number> is now <good>published</good>: "
			+ "{changed, plural, one {<number>#</number> message} other {<number>#</number> messages}} changed, "
			+ "<number>{removed}</number> removed, "
			+ "{rules, plural, one {<number>#</number> rule file} other {<number>#</number> rule files}}.")
	@NotNull Message done(long revision, int changed, int removed, int rules);

	/**
	 * Answers a publication without a change.
	 *
	 * @return the message
	 */
	@Kind(MessageKind.ANSWER)
	@Default("<soft>Nothing to publish</soft>: translations/ matches the network.")
	@NotNull Message nothing();

	/**
	 * Tells why the changes could not be published.
	 *
	 * @param reason what went wrong
	 * @return the message
	 */
	@Kind(MessageKind.REFUSAL)
	@Default("The changes <bad>cannot be published</bad>: <name>{reason}</name>")
	@NotNull Message failed(@NotNull String reason);
}
