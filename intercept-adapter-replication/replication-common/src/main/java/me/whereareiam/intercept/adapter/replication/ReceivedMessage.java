package me.whereareiam.intercept.adapter.replication;

import lombok.Value;
import me.whereareiam.intercept.replication.model.Replicated;
import org.jetbrains.annotations.NotNull;

/**
 * A message as it arrived, with the instance that sent it.
 */
@Value
class ReceivedMessage {
	/**
	 * The sending instance.
	 */
	@NotNull String instance;
	/**
	 * What it sent.
	 */
	@NotNull Replicated message;
}
