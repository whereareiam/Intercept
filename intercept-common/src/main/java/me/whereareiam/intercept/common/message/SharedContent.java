package me.whereareiam.intercept.common.message;

import lombok.Value;
import me.whereareiam.intercept.message.model.SharedChanges;
import me.whereareiam.intercept.message.model.SharedMessage;
import me.whereareiam.intercept.message.model.SharedRule;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * The shared messages and rule files as folders hold them: each message with the file it is written in, and the text
 * of each rule file by its path.
 */
@Value
class SharedContent {
	@NotNull Map<SharedChanges.MessageKey, FileText> messages;
	@NotNull Map<String, String> rules;

	static @NotNull SharedContent of(@NotNull SharedSnapshot snapshot) {
		Map<SharedChanges.MessageKey, FileText> messages = new LinkedHashMap<>();
		for (SharedMessage message : snapshot.getMessages()) {
			SharedChanges.MessageKey key = new SharedChanges.MessageKey(message.getLanguage(), message.getKey());
			messages.put(key, new FileText(message.getFile(), message.getText()));
		}

		Map<String, String> rules = new TreeMap<>();
		for (SharedRule rule : snapshot.getRules()) rules.put(rule.getPath(), rule.getContent());

		return new SharedContent(messages, rules);
	}

	/**
	 * A message's text and the file it is written in, such as {@code server/format.yml}.
	 */
	@Value
	static class FileText {
		@NotNull String file;
		@NotNull String text;
	}
}
