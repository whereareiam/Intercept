package me.whereareiam.intercept.persistence;

import me.whereareiam.intercept.model.shared.SharedChanges;
import me.whereareiam.intercept.model.shared.SharedMessage;
import me.whereareiam.intercept.model.shared.SharedRule;
import me.whereareiam.intercept.model.shared.SharedSnapshot;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * {@link SharedStore} without a database, for tests: the network's messages of one test.
 */
public final class InMemorySharedStore implements SharedStore {
	private SharedSnapshot snapshot = SharedSnapshot.EMPTY;

	@Override
	public @NotNull SharedSnapshot load() {
		return snapshot;
	}

	@Override
	public long revision() {
		return snapshot.getRevision();
	}

	@Override
	public long apply(@NotNull SharedChanges changes) {
		if (changes.isEmpty()) return revision();

		snapshot = new SharedSnapshot(revision() + 1, messages(changes), rules(changes));
		return revision();
	}

	private List<SharedMessage> messages(SharedChanges changes) {
		Set<SharedChanges.MessageKey> replaced = changes.getMessages().stream()
				.map(InMemorySharedStore::key)
				.collect(Collectors.toSet());
		replaced.addAll(changes.getRemovedMessages());

		List<SharedMessage> messages = new ArrayList<>(snapshot.getMessages());
		messages.removeIf(message -> replaced.contains(key(message)));
		messages.addAll(changes.getMessages());

		return messages;
	}

	private List<SharedRule> rules(SharedChanges changes) {
		Set<String> replaced = changes.getRules().stream()
				.map(SharedRule::getPath)
				.collect(Collectors.toSet());
		replaced.addAll(changes.getRemovedRules());

		List<SharedRule> rules = new ArrayList<>(snapshot.getRules());
		rules.removeIf(rule -> replaced.contains(rule.getPath()));
		rules.addAll(changes.getRules());

		return rules;
	}

	private static SharedChanges.MessageKey key(SharedMessage message) {
		return new SharedChanges.MessageKey(message.getLanguage(), message.getKey());
	}
}
