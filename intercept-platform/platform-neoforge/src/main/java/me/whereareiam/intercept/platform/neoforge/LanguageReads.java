package me.whereareiam.intercept.platform.neoforge;

import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageService;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reads the languages of every player who logs in, without holding up the thread that asks for them, and forgets them
 * when the connection they were read for has ended.
 *
 * @param <C> a player's connection
 */
@RequiredArgsConstructor
final class LanguageReads<C> {
	private final @NotNull LanguageService languages;
	private final @NotNull Executor readers;
	private final @NotNull Logger logger;
	private final Map<C, Read> reads = new ConcurrentHashMap<>();

	/**
	 * Tells whether a player's languages are read, and starts reading them when their connection is asked about for the
	 * first time. A read that failed is over as well: the player then sees their client's language.
	 *
	 * @param connection the connection the player logs in through
	 * @param uniqueId   the player
	 * @return whether the read is over
	 */
	boolean isRead(@NotNull C connection, @NotNull UUID uniqueId) {
		return reads.computeIfAbsent(connection, ignored -> read(uniqueId)).over().isDone();
	}

	/**
	 * Forgets what was read for a connection that has ended, once the read is over.
	 *
	 * @param connection the connection, which may never have got as far as a login
	 */
	void end(@NotNull C connection) {
		Read read = reads.remove(connection);
		if (read == null) return;

		read.over().thenRun(() -> languages.unload(read.uniqueId()));
	}

	private Read read(UUID uniqueId) {
		CompletableFuture<Void> over = CompletableFuture
				.runAsync(() -> languages.load(uniqueId), readers)
				.exceptionally(failure -> {
					report(uniqueId, failure);
					return null;
				});

		return new Read(uniqueId, over);
	}

	private void report(UUID uniqueId, Throwable failure) {
		String message = "Cannot read the language player " + uniqueId + " chose, so they see their client's";
		logger.log(Level.WARNING, message, failure);
	}

	/**
	 * The read for one connection.
	 *
	 * @param uniqueId the player whose languages are read
	 * @param over     completes when the read has ended, successfully or not
	 */
	private record Read(@NotNull UUID uniqueId, @NotNull CompletableFuture<Void> over) {
	}
}
