package me.whereareiam.intercept.message.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * The changes one publication makes to what the network shares.
 */
@Value
public class SharedChanges {
	/**
	 * Messages to add or replace.
	 */
	@NotNull List<SharedMessage> messages;
	/**
	 * Messages to remove.
	 */
	@NotNull List<MessageKey> removedMessages;
	/**
	 * Rule files to add or replace.
	 */
	@NotNull List<SharedRule> rules;
	/**
	 * Paths of rule files to remove.
	 */
	@NotNull List<String> removedRules;

	public SharedChanges(
			@NotNull List<SharedMessage> messages,
			@NotNull List<MessageKey> removedMessages,
			@NotNull List<SharedRule> rules,
			@NotNull List<String> removedRules
	) {
		this.messages = List.copyOf(messages);
		this.removedMessages = List.copyOf(removedMessages);
		this.rules = List.copyOf(rules);
		this.removedRules = List.copyOf(removedRules);
	}

	/**
	 * Tells whether there is nothing to change.
	 *
	 * @return whether the changes are empty
	 */
	public boolean isEmpty() {
		return messages.isEmpty() && removedMessages.isEmpty() && rules.isEmpty() && removedRules.isEmpty();
	}

	/**
	 * Identifies one message: a key in one language.
	 */
	@Value
	public static class MessageKey {
		@NotNull Locale language;
		@NotNull String key;
	}
}
