package me.whereareiam.intercept.common.language;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.language.LanguageApplier;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.language.LanguageStore;
import me.whereareiam.intercept.language.model.StoredLanguages;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import me.whereareiam.intercept.replication.ReplicationService;
import me.whereareiam.intercept.replication.model.LanguageChosen;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Keeps the languages of the players on this instance in memory, stores what is new about them and replicates choices.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class DefaultLanguageService implements LanguageService, RuntimeLifecycle {
	private final @NotNull LanguageStore store;
	private final @NotNull ReportedLanguageWriter writer;
	private final @NotNull LanguageApplier applier;
	private final @NotNull ReplicationService replication;
	private final @NotNull ConfiguredLanguages languages;
	private final Map<UUID, Known> players = new ConcurrentHashMap<>();
	// Puts what is learned about a choice in order: while the store is read, a newer choice can be made or arrive.
	private final AtomicLong clock = new AtomicLong();

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.RUNTIME;
	}

	@Override
	public void initialize() {
		replication.subscribe(LanguageChosen.class, this::receive);
	}

	@Override
	public void shutdown() {
		players.clear();
	}

	@Override
	public @NotNull Optional<Locale> chosen(@NotNull UUID uniqueId) {
		return Optional.ofNullable(players.get(uniqueId)).map(Known::chosen);
	}

	@Override
	public @NotNull Locale effective(@NotNull UUID uniqueId) {
		return Optional.ofNullable(players.get(uniqueId)).map(Known::effective).orElseGet(this::defaultLanguage);
	}

	@Override
	public void choose(@NotNull UUID uniqueId, @NotNull Locale language) {
		if (!available().contains(language))
			throw new IllegalArgumentException(language.toLanguageTag() + " is not one of the available languages");

		store.saveChoice(uniqueId, language);
		learn(uniqueId, language);
		applier.apply(uniqueId, language);
		replication.publish(new LanguageChosen(uniqueId, language));
	}

	@Override
	public void reset(@NotNull UUID uniqueId) {
		store.deleteChoice(uniqueId);
		learn(uniqueId, null);
		applier.apply(uniqueId, null);
		replication.publish(new LanguageChosen(uniqueId, null));
	}

	// The writer is told within the change, so the language reported last is the one stored last.
	@Override
	public void report(@NotNull UUID uniqueId, @NotNull Locale language) {
		players.computeIfPresent(uniqueId, (id, known) -> {
			if (language.equals(known.reported())) return known;

			writer.write(id, language);
			return known.report(language);
		});
	}

	@Override
	public void load(@NotNull UUID uniqueId) {
		players.compute(uniqueId, (id, known) -> (known == null ? Known.NOTHING : known).load());

		long asked = clock.incrementAndGet();
		StoredLanguages stored = store.find(uniqueId);
		players.computeIfPresent(uniqueId, (id, known) -> known.read(stored, asked));
	}

	@Override
	public void unload(@NotNull UUID uniqueId) {
		players.computeIfPresent(uniqueId, (id, known) -> known.unload());
	}

	@Override
	public @NotNull Set<Locale> available() {
		return languages.available();
	}

	@Override
	public @NotNull Locale defaultLanguage() {
		return languages.defaultLanguage();
	}

	// Another instance stored the choice already; this one only follows it for a player who is here.
	private void receive(LanguageChosen message) {
		if (!learn(message.getUniqueId(), message.getLanguage())) return;

		applier.apply(message.getUniqueId(), message.getLanguage());
	}

	// Tells whether this instance keeps the player's choice at all, which it does for those who are here.
	private boolean learn(UUID uniqueId, @Nullable Locale language) {
		long now = clock.incrementAndGet();

		return players.computeIfPresent(uniqueId, (id, known) -> known.learn(language, now)) != null;
	}

	/**
	 * What this instance knows of a player's languages.
	 *
	 * @param chosen      the language they chose, or {@code null} while they follow their client
	 * @param learned     when that was learned, by the service's clock
	 * @param reported    the language their client reported last, {@link Locale#ROOT} when its code could not be read, or
	 *                    {@code null} while none is known
	 * @param connections how many of the player's connections they are loaded for
	 */
	private record Known(@Nullable Locale chosen, long learned, @Nullable Locale reported, int connections) {
		private static final Known NOTHING = new Known(null, 0, null, 0);

		private @Nullable Locale effective() {
			if (chosen != null) return chosen;

			return Locale.ROOT.equals(reported) ? null : reported;
		}

		private Known load() {
			return new Known(chosen, learned, reported, connections + 1);
		}

		// Nothing is left to know once the last connection has ended.
		private @Nullable Known unload() {
			return connections > 1 ? new Known(chosen, learned, reported, connections - 1) : null;
		}

		// What the client reported to this instance is newer than what is stored of an earlier visit.
		private Known read(StoredLanguages stored, long asked) {
			return learn(stored.getChosen(), asked).report(reported == null ? stored.getReported() : reported);
		}

		// What was learned later stays, whichever arrives first.
		private Known learn(@Nullable Locale language, long when) {
			return when < learned ? this : new Known(language, when, reported, connections);
		}

		private Known report(@Nullable Locale language) {
			return new Known(chosen, learned, language, connections);
		}
	}
}
