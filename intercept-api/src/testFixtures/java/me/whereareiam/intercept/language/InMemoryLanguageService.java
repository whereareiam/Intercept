package me.whereareiam.intercept.language;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * {@link LanguageService} without a store and a server, for tests: a choice counts at once and for everyone, a reported
 * language for the players whose languages are loaded.
 */
public final class InMemoryLanguageService implements LanguageService {
	private final Map<UUID, Locale> choices = new HashMap<>();
	private final Map<UUID, Locale> reported = new HashMap<>();
	private final Locale defaultLanguage;
	private final Set<Locale> available;

	/**
	 * The player of every connection languages are loaded for, so a player with two connections is here twice.
	 */
	@Getter
	private final List<UUID> loaded = new ArrayList<>();
	private Runnable duringNextLoad = () -> {
	};

	/**
	 * @param defaultLanguage the network's default language, which players can choose
	 * @param others          the other languages they can choose
	 */
	public InMemoryLanguageService(@NotNull Locale defaultLanguage, @NotNull Locale... others) {
		this.defaultLanguage = defaultLanguage;
		this.available = Stream.concat(Stream.of(defaultLanguage), Stream.of(others)).collect(Collectors.toUnmodifiableSet());
	}

	/**
	 * Lets something happen while the next languages are read, such as a player who leaves. The read fails with what it
	 * throws.
	 *
	 * @param event what happens
	 */
	public void duringNextLoad(@NotNull Runnable event) {
		duringNextLoad = event;
	}

	@Override
	public @NotNull Optional<Locale> chosen(@NotNull UUID uniqueId) {
		return Optional.ofNullable(choices.get(uniqueId));
	}

	@Override
	public @NotNull Locale effective(@NotNull UUID uniqueId) {
		return chosen(uniqueId)
				.or(() -> Optional.ofNullable(reported.get(uniqueId)).filter(language -> !language.equals(Locale.ROOT)))
				.orElse(defaultLanguage);
	}

	@Override
	public void choose(@NotNull UUID uniqueId, @NotNull Locale language) {
		if (!available.contains(language)) throw new IllegalArgumentException(language + " is not available");

		choices.put(uniqueId, language);
	}

	@Override
	public void reset(@NotNull UUID uniqueId) {
		choices.remove(uniqueId);
	}

	@Override
	public void load(@NotNull UUID uniqueId) {
		Runnable event = duringNextLoad;
		duringNextLoad = () -> {
		};

		loaded.add(uniqueId);
		event.run();
	}

	@Override
	public void report(@NotNull UUID uniqueId, @NotNull Locale language) {
		if (loaded.contains(uniqueId)) reported.put(uniqueId, language);
	}

	@Override
	public void unload(@NotNull UUID uniqueId) {
		if (!loaded.remove(uniqueId)) throw new IllegalStateException(uniqueId + " is unloaded more often than loaded");
	}

	@Override
	public @NotNull Set<Locale> available() {
		return available;
	}

	@Override
	public @NotNull Locale defaultLanguage() {
		return defaultLanguage;
	}
}
