package me.whereareiam.intercept.interception.common.outgoing;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.TextForm;
import me.whereareiam.intercept.interception.type.Surface;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * The texts sent a moment ago, where the receivers of one message find each other. Texts are compared by value, since
 * a command or a plugin may build an equal text for every receiver.
 *
 * <p>A text is kept for a tick, counted from its first receiver, and only the newest texts are kept. A broadcast is
 * over by then, and translators of other plugins, which cannot tell when their texts change, are asked again.</p>
 *
 * @param <T> the library's text
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
final class RecentTexts<T> {
	static final long LIFETIME = TimeUnit.MILLISECONDS.toNanos(50);
	// Well above what other threads send while one of them hands a broadcast to every player.
	static final int LIMIT = 64;

	private final Deque<SentText<T>> newestFirst = new ArrayDeque<>();

	private final @NotNull LongSupplier clock;

	/**
	 * Returns the text a receiver shares with the ones before it, or starts a new one.
	 *
	 * @param surface where the text is shown
	 * @param text    the text in the receiver's packet
	 * @param form    how the text is read and written
	 * @return the text and its translations so far
	 */
	@NotNull SentText<T> find(@NotNull Surface surface, @NotNull T text, @NotNull TextForm<T> form) {
		int hash = text.hashCode();

		synchronized (newestFirst) {
			long now = clock.getAsLong();
			while (!newestFirst.isEmpty() && now - newestFirst.getLast().getSentAt() >= LIFETIME) newestFirst.removeLast();

			for (SentText<T> sent : newestFirst)
				if (sent.matches(surface, text, form, hash)) return sent;

			if (newestFirst.size() == LIMIT) newestFirst.removeLast();
			SentText<T> added = new SentText<>(surface, text, form, hash, now);
			newestFirst.addFirst(added);

			return added;
		}
	}
}
