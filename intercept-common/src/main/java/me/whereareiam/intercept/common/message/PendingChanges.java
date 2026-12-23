package me.whereareiam.intercept.common.message;

import lombok.Value;
import me.whereareiam.intercept.message.model.SharedChanges;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * What an administrator changed in {@code translations/} and has not published.
 */
@Value
class PendingChanges {
	static final PendingChanges NONE = new PendingChanges(Map.of(), List.of(), Map.of(), List.of());

	@NotNull Map<SharedChanges.MessageKey, SharedContent.FileText> messages;
	@NotNull List<SharedChanges.MessageKey> removedMessages;
	@NotNull Map<String, String> rules;
	@NotNull List<String> removedRules;

	/**
	 * Compares the folders an administrator edits with the revision they were written from.
	 *
	 * @param base    the revision
	 * @param working the folders as they are now
	 * @return the changes, empty when the folders match the revision
	 */
	static @NotNull PendingChanges between(@NotNull SharedContent base, @NotNull SharedContent working) {
		return new PendingChanges(
				changed(base.getMessages(), working.getMessages()),
				removed(base.getMessages(), working.getMessages()),
				changed(base.getRules(), working.getRules()),
				removed(base.getRules(), working.getRules())
		);
	}

	private static <K, V> Map<K, V> changed(Map<K, V> base, Map<K, V> working) {
		Map<K, V> changed = new LinkedHashMap<>();
		working.forEach((key, value) -> {
			if (!value.equals(base.get(key))) changed.put(key, value);
		});

		return changed;
	}

	private static <K, V> List<K> removed(Map<K, V> base, Map<K, V> working) {
		return base.keySet().stream()
				.filter(key -> !working.containsKey(key))
				.toList();
	}

	boolean isEmpty() {
		return messages.isEmpty() && removedMessages.isEmpty() && rules.isEmpty() && removedRules.isEmpty();
	}

	/**
	 * Puts the changes on top of a revision.
	 *
	 * @param revision the revision
	 * @return what the folders hold when the changes are kept
	 */
	@NotNull SharedContent applyTo(@NotNull SharedContent revision) {
		Map<SharedChanges.MessageKey, SharedContent.FileText> messages = new LinkedHashMap<>(revision.getMessages());
		removedMessages.forEach(messages::remove);
		messages.putAll(this.messages);

		Map<String, String> rules = new TreeMap<>(revision.getRules());
		removedRules.forEach(rules::remove);
		rules.putAll(this.rules);

		return new SharedContent(messages, rules);
	}
}
