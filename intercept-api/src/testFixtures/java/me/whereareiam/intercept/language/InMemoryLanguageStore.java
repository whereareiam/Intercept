package me.whereareiam.intercept.language;

import lombok.Getter;
import me.whereareiam.intercept.language.model.StoredLanguages;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicReference;

/**
 * {@link LanguageStore} without a database, for tests: the languages stored in one test, on whichever thread.
 */
public final class InMemoryLanguageStore implements LanguageStore {
	private static final Runnable NOTHING = () -> {
	};

	private final Map<UUID, StoredLanguages> players = new ConcurrentHashMap<>();
	private final AtomicReference<Runnable> duringNextRead = new AtomicReference<>(NOTHING);
	private final AtomicReference<Runnable> duringNextReport = new AtomicReference<>(NOTHING);

	/**
	 * The reported languages that were stored, in order. A test of something that stores them on its own thread waits
	 * for the next one.
	 */
	@Getter
	private final BlockingQueue<Report> reports = new LinkedBlockingQueue<>();

	/**
	 * Lets something happen after the next languages were read and before the reader has them, such as another choice.
	 * The read fails with what it throws.
	 *
	 * @param event what happens
	 */
	public void duringNextRead(@NotNull Runnable event) {
		duringNextRead.set(event);
	}

	/**
	 * Lets something happen before the next reported language is stored, such as a database that takes its time. The
	 * write fails with what it throws.
	 *
	 * @param event what happens
	 */
	public void duringNextReport(@NotNull Runnable event) {
		duringNextReport.set(event);
	}

	@Override
	public @NotNull StoredLanguages find(@NotNull UUID uniqueId) {
		StoredLanguages stored = players.getOrDefault(uniqueId, StoredLanguages.NONE);
		duringNextRead.getAndSet(NOTHING).run();

		return stored;
	}

	@Override
	public void saveChoice(@NotNull UUID uniqueId, @NotNull Locale language) {
		players.merge(
				uniqueId,
				new StoredLanguages(language, null),
				(stored, added) -> new StoredLanguages(language, stored.getReported())
		);
	}

	@Override
	public void deleteChoice(@NotNull UUID uniqueId) {
		players.computeIfPresent(uniqueId, (id, stored) -> new StoredLanguages(null, stored.getReported()));
	}

	@Override
	public void saveReported(@NotNull UUID uniqueId, @NotNull Locale language) {
		duringNextReport.getAndSet(NOTHING).run();

		players.merge(
				uniqueId,
				new StoredLanguages(null, language),
				(stored, added) -> new StoredLanguages(stored.getChosen(), language)
		);
		reports.add(new Report(uniqueId, language));
	}

	/**
	 * A language that was stored because a player's client reported it.
	 *
	 * @param uniqueId the player
	 * @param language the language
	 */
	public record Report(@NotNull UUID uniqueId, @NotNull Locale language) {
	}
}
