package me.whereareiam.intercept.common.language;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.common.translation.DefaultTranslationService;
import me.whereareiam.intercept.language.LanguageApplier;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.StartupPhase;
import me.whereareiam.intercept.model.replication.LanguageChosen;
import me.whereareiam.intercept.persistence.LanguageStore;
import me.whereareiam.intercept.replication.ReplicationService;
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
 * Keeps the choices of the players on this instance in memory, stores each choice and replicates it.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class DefaultLanguageService implements LanguageService, RuntimeLifecycle {
	private final @NotNull LanguageStore store;
	private final @NotNull LanguageApplier applier;
	private final @NotNull ReplicationService replication;
	private final @NotNull DefaultTranslationService translations;
	private final Map<UUID, Choice> choices = new ConcurrentHashMap<>();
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
		choices.clear();
	}

	@Override
	public @NotNull Optional<Locale> chosen(@NotNull UUID uniqueId) {
		return Optional.ofNullable(choices.get(uniqueId)).map(Choice::language);
	}

	@Override
	public void choose(@NotNull UUID uniqueId, @NotNull Locale language) {
		if (!available().contains(language))
			throw new IllegalArgumentException(language.toLanguageTag() + " is not one of the available languages");

		store.save(uniqueId, language);
		learn(uniqueId, language);
		applier.apply(uniqueId, language);
		replication.publish(new LanguageChosen(uniqueId, language));
	}

	@Override
	public void reset(@NotNull UUID uniqueId) {
		store.delete(uniqueId);
		learn(uniqueId, null);
		applier.apply(uniqueId, null);
		replication.publish(new LanguageChosen(uniqueId, null));
	}

	@Override
	public void load(@NotNull UUID uniqueId) {
		choices.compute(uniqueId, (id, choice) -> (choice == null ? Choice.NONE : choice).load());

		long asked = clock.incrementAndGet();
		Locale stored = store.find(uniqueId).orElse(null);
		choices.computeIfPresent(uniqueId, (id, choice) -> choice.learn(stored, asked));
	}

	@Override
	public void unload(@NotNull UUID uniqueId) {
		choices.computeIfPresent(uniqueId, (id, choice) -> choice.unload());
	}

	@Override
	public @NotNull Set<Locale> available() {
		return translations.languages();
	}

	// Another instance stored the choice already; this one only follows it for a player who is here.
	private void receive(LanguageChosen message) {
		if (!learn(message.getUniqueId(), message.getLanguage())) return;

		applier.apply(message.getUniqueId(), message.getLanguage());
	}

	// Tells whether this instance keeps the player's choice at all, which it does for those who are here.
	private boolean learn(UUID uniqueId, @Nullable Locale language) {
		long now = clock.incrementAndGet();

		return choices.computeIfPresent(uniqueId, (id, choice) -> choice.learn(language, now)) != null;
	}

	/**
	 * What this instance knows of a player's choice.
	 *
	 * @param language    the language they chose, or {@code null} while they follow their client
	 * @param learned     when that was learned, by the service's clock
	 * @param connections how many of the player's connections it is loaded for
	 */
	private record Choice(@Nullable Locale language, long learned, int connections) {
		private static final Choice NONE = new Choice(null, 0, 0);

		private Choice load() {
			return new Choice(language, learned, connections + 1);
		}

		// Nothing is left to know once the last connection has ended.
		private @Nullable Choice unload() {
			return connections > 1 ? new Choice(language, learned, connections - 1) : null;
		}

		// What was learned later stays, whichever arrives first.
		private Choice learn(@Nullable Locale language, long when) {
			return when < learned ? this : new Choice(language, when, connections);
		}
	}
}
