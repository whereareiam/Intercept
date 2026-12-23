package me.whereareiam.intercept.message;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.intercept.model.message.PublishResult;
import me.whereareiam.intercept.model.message.RuleFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * {@link MessageService} without folders and a store, for tests: the test says what is in use, and reads what was
 * asked for.
 */
public final class RecordingMessageService implements MessageService {
	private final List<Runnable> listeners = new ArrayList<>();
	private List<RuleFile> rules = List.of();

	/**
	 * Who published, in order.
	 */
	@Getter
	private final List<String> authors = new ArrayList<>();
	/**
	 * How often everything was read again.
	 */
	@Getter
	private int reloads;
	/**
	 * The revisions asked for, in order. A test of something that asks on its own thread waits for the next one.
	 */
	@Getter
	private final BlockingQueue<Long> refreshes = new LinkedBlockingQueue<>();
	/**
	 * What the next publication answers.
	 */
	@Setter
	private @NotNull PublishResult result = new PublishResult(0, 0, 0, 0);
	/**
	 * What publishing, reloading and refreshing fail with, or {@code null} while they work.
	 */
	@Setter
	private volatile @Nullable RuntimeException failure;

	/**
	 * Puts rule files in use and tells the listeners, as a reload does.
	 *
	 * @param rules the files, lowest precedence first
	 */
	public void use(@NotNull List<RuleFile> rules) {
		this.rules = List.copyOf(rules);
		listeners.forEach(Runnable::run);
	}

	@Override
	public @NotNull PublishResult publish(@NotNull String author) {
		authors.add(author);
		failIfAsked();

		return result;
	}

	@Override
	public void reload() {
		reloads++;
		failIfAsked();
	}

	@Override
	public void refresh(long revision) {
		refreshes.add(revision);
		failIfAsked();
	}

	@Override
	public long revision() {
		return result.getRevision();
	}

	@Override
	public @NotNull List<RuleFile> rules() {
		return rules;
	}

	@Override
	public void onChange(@NotNull Runnable listener) {
		listeners.add(listener);
	}

	private void failIfAsked() {
		RuntimeException asked = failure;
		if (asked != null) throw asked;
	}
}
