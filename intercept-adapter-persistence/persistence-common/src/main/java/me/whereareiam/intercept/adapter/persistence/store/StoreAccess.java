package me.whereareiam.intercept.adapter.persistence.store;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.intercept.persistence.exception.StoreException;
import org.jdbi.v3.core.JdbiException;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Tells whoever uses a store that the database failed, without the exceptions of Jdbi, which only this module knows.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class StoreAccess {
	/**
	 * Runs an access that answers something.
	 *
	 * @param purpose what it does, such as {@code read the shared messages}
	 * @param access  the access
	 * @param <T>     what it answers
	 * @return the answer
	 * @throws StoreException when the database cannot be reached or refuses the access
	 */
	static <T> T get(@NotNull String purpose, @NotNull Supplier<T> access) {
		try {
			return access.get();
		} catch (JdbiException failure) {
			throw new StoreException("Cannot " + purpose + ": " + failure.getMessage(), failure);
		}
	}

	/**
	 * Runs an access that answers nothing.
	 *
	 * @param purpose what it does, such as {@code store the language of a player}
	 * @param access  the access
	 * @throws StoreException when the database cannot be reached or refuses the access
	 */
	static void run(@NotNull String purpose, @NotNull Runnable access) {
		get(purpose, () -> {
			access.run();
			return null;
		});
	}
}
