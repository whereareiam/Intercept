package me.whereareiam.intercept.persistence.exception;

import org.jetbrains.annotations.NotNull;

/**
 * What Intercept stores could not be read or written, such as while the database is down. Nothing was changed, and
 * what was in use stays in use.
 */
public class StoreException extends RuntimeException {
	/**
	 * @param message what could not be done
	 * @param cause   why, as the storage reports it
	 */
	public StoreException(@NotNull String message, @NotNull Throwable cause) {
		super(message, cause);
	}
}
