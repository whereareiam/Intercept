package me.whereareiam.intercept.replication;

import lombok.Getter;
import me.whereareiam.intercept.model.replication.Replicated;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * {@link ReplicationService} without a network, for tests: it remembers what this instance sent, and the test sends
 * what another one would.
 */
public final class RecordingReplicationService implements ReplicationService {
	private final Map<Class<?>, List<Consumer<Replicated>>> listeners = new HashMap<>();

	/**
	 * What this instance sent, in order.
	 */
	@Getter
	private final List<Replicated> published = new ArrayList<>();

	@Override
	public void publish(@NotNull Replicated message) {
		published.add(message);
	}

	@Override
	public <T extends Replicated> void subscribe(@NotNull Class<T> type, @NotNull Consumer<T> listener) {
		listeners.computeIfAbsent(type, ignored -> new ArrayList<>()).add(message -> listener.accept(type.cast(message)));
	}

	/**
	 * Calls the listeners as for a message another instance sent.
	 *
	 * @param message the message
	 */
	public void receive(@NotNull Replicated message) {
		listeners.getOrDefault(message.getClass(), List.of()).forEach(listener -> listener.accept(message));
	}
}
