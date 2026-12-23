package me.whereareiam.intercept.replication.transport.exception;

import org.jetbrains.annotations.NotNull;

/**
 * A message could not be handed to the network, such as while Redis is down. No other instance received it.
 */
public class TransportException extends RuntimeException {
	/**
	 * @param message what could not be done
	 * @param cause   why, as the transport's library reports it
	 */
	public TransportException(@NotNull String message, @NotNull Throwable cause) {
		super(message, cause);
	}
}
