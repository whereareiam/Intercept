package me.whereareiam.intercept.adapter.replication;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.intercept.replication.model.LanguageChosen;
import me.whereareiam.intercept.replication.model.ReloadRequested;
import me.whereareiam.intercept.replication.model.Replicated;
import me.whereareiam.intercept.replication.model.RevisionPublished;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * Writes replicated messages as one line of fields separated by spaces, starting with the sending instance and the
 * message type: {@code <instance> language <uuid> <tag or ->}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class MessageLineMapper {
	private static final String NONE = "-";

	/**
	 * Writes a message.
	 *
	 * @param instance the sending instance
	 * @param message  the message
	 * @return the line
	 */
	static @NotNull String toLine(@NotNull String instance, @NotNull Replicated message) {
		String body = switch (message) {
			case RevisionPublished published -> "revision " + published.getRevision();
			case LanguageChosen chosen -> "language " + chosen.getUniqueId() + " " + tag(chosen.getLanguage());
			case ReloadRequested ignored -> "reload";
		};

		return instance + " " + body;
	}

	/**
	 * Reads a line.
	 *
	 * @param line the line
	 * @return the message and its sender, or {@code null} for a line of an unknown type
	 * @throws IllegalArgumentException when a field of a known type cannot be read
	 */
	static @Nullable ReceivedMessage fromLine(@NotNull String line) {
		String[] fields = line.split(" ");
		if (fields.length < 2) return null;

		Replicated message = switch (fields[1]) {
			case "revision" -> fields.length == 3 ? new RevisionPublished(Long.parseLong(fields[2])) : null;
			case "language" -> fields.length == 4 ? new LanguageChosen(UUID.fromString(fields[2]), language(fields[3])) : null;
			case "reload" -> new ReloadRequested();
			default -> null;
		};

		return message == null ? null : new ReceivedMessage(fields[0], message);
	}

	private static String tag(@Nullable Locale language) {
		return language == null ? NONE : language.toLanguageTag();
	}

	private static @Nullable Locale language(String tag) {
		return NONE.equals(tag) ? null : Locale.forLanguageTag(tag);
	}
}
