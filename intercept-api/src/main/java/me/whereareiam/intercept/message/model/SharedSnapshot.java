package me.whereareiam.intercept.message.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Everything the network shares at one revision.
 */
@Value
public class SharedSnapshot {
	public static final SharedSnapshot EMPTY = new SharedSnapshot(0, List.of(), List.of());

	long revision;
	@NotNull List<SharedMessage> messages;
	@NotNull List<SharedRule> rules;

	public SharedSnapshot(long revision, @NotNull List<SharedMessage> messages, @NotNull List<SharedRule> rules) {
		this.revision = revision;
		this.messages = List.copyOf(messages);
		this.rules = List.copyOf(rules);
	}
}
