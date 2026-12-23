package me.whereareiam.intercept.common.language;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageStore;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Stores the languages clients report on a thread of its own, because they are reported on threads that must not wait
 * for the database.
 *
 * <p>Of the languages a client reports while it waits for its turn, only the newest is stored, so a client that changes
 * its language all the time cannot pile up writes.</p>
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class ReportedLanguageWriter implements RuntimeLifecycle {
	private final @NotNull LanguageStore store;
	private final @Named("intercept") @NotNull Logger logger;
	private final Map<UUID, Locale> waiting = new ConcurrentHashMap<>();
	private ExecutorService writer;

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.RUNTIME;
	}

	@Override
	public void initialize() {
		writer = Executors.newSingleThreadExecutor(Thread.ofPlatform()
				.daemon()
				.name("Intercept language writer")
				.factory());
	}

	// The write under way ends before the database closes. What still waits is dropped, so stopping never takes long: the
	// client reports its language again on the player's next visit.
	@Override
	public void shutdown() {
		waiting.clear();
		if (writer != null) writer.close();
	}

	/**
	 * Stores the language a player's client reported, soon and without waiting for it.
	 *
	 * @param player   the player
	 * @param language the language
	 */
	void write(@NotNull UUID player, @NotNull Locale language) {
		if (waiting.put(player, language) != null) return;

		CompletableFuture.runAsync(() -> store(player), writer).exceptionally(failure -> {
			logger.log(Level.WARNING, "Cannot store the language of player " + player + "'s game", failure);
			return null;
		});
	}

	private void store(UUID player) {
		Locale language = waiting.remove(player);
		if (language != null) store.saveReported(player, language);
	}
}
