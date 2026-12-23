package me.whereareiam.intercept.common.message;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.common.translation.DefaultTranslationService;
import me.whereareiam.intercept.common.translation.RemoteBundles;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import me.whereareiam.intercept.message.MessageService;
import me.whereareiam.intercept.message.SharedStore;
import me.whereareiam.intercept.message.model.PublishResult;
import me.whereareiam.intercept.message.model.RuleFile;
import me.whereareiam.intercept.message.model.SharedChanges;
import me.whereareiam.intercept.message.model.SharedMessage;
import me.whereareiam.intercept.message.model.SharedRule;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import me.whereareiam.intercept.replication.ReplicationService;
import me.whereareiam.intercept.replication.model.ReloadRequested;
import me.whereareiam.intercept.replication.model.RevisionPublished;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Keeps the shared layer, the shared folders and the database in step. A publication sends the administrator's
 * changes to the database; every instance then loads the new revision, either when replication announces it or when
 * {@link RevisionPoll} finds it.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class DefaultMessageService implements MessageService, RuntimeLifecycle {
	private final @NotNull SharedStore store;
	private final @NotNull ReplicationService replication;
	private final @NotNull DefaultTranslationService translations;
	private final @NotNull RemoteBundles remote;
	private final @NotNull SharedFolders folders;
	private final @NotNull RuleFiles ruleFiles;
	private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

	private volatile SharedSnapshot snapshot = SharedSnapshot.EMPTY;

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.RUNTIME;
	}

	@Override
	public void initialize() {
		translations.onChange(this::changed);
		use(store.load());

		replication.subscribe(RevisionPublished.class, published -> refresh(published.getRevision()));
		replication.subscribe(ReloadRequested.class, ignored -> reload());
	}

	/**
	 * Keeps what is in use: the catalog and the replication it listens to stop after this lifecycle.
	 */
	@Override
	public void shutdown() {
	}

	@Override
	public synchronized @NotNull PublishResult publish(@NotNull String author) {
		SharedChanges changes = changes(pending(), author);
		if (changes.isEmpty()) return new PublishResult(revision(), 0, 0, 0);

		long revision = store.apply(changes);
		try {
			use(store.load(), PendingChanges.NONE);
		} catch (IOException exception) {
			throw new UncheckedIOException("Published revision " + revision + ", but cannot rewrite translations/", exception);
		}
		replication.publish(new RevisionPublished(revision));

		return new PublishResult(
				revision,
				changes.getMessages().size(),
				changes.getRemovedMessages().size(),
				changes.getRules().size() + changes.getRemovedRules().size()
		);
	}

	@Override
	public synchronized void reload() {
		use(store.load());
		translations.reload();
	}

	@Override
	public void refresh(long revision) {
		long known = revision();
		if (revision >= 0 && revision <= known) return;
		if (revision < 0 && store.revision() <= known) return;

		synchronized (this) {
			SharedSnapshot latest = store.load();
			if (latest.getRevision() > revision()) use(latest);
		}
	}

	@Override
	public long revision() {
		return snapshot.getRevision();
	}

	@Override
	public @NotNull List<RuleFile> rules() {
		return ruleFiles.getInUse();
	}

	@Override
	public void onChange(@NotNull Runnable listener) {
		listeners.add(listener);
	}

	private void use(SharedSnapshot latest) {
		try {
			use(latest, folders.pending());
		} catch (IOException exception) {
			throw new UncheckedIOException("Cannot load revision " + latest.getRevision() + " of the shared messages", exception);
		}
	}

	private void use(SharedSnapshot latest, PendingChanges pending) throws IOException {
		folders.write(latest, pending);
		snapshot = latest;
		translations.useShared(latest);
		// Last, so that a rule file of this server that cannot be read holds back the rules and not the network's texts.
		ruleFiles.use(latest);

		changed();
	}

	private void changed() {
		listeners.forEach(Runnable::run);
	}

	private PendingChanges pending() {
		try {
			return folders.pending();
		} catch (IOException exception) {
			throw new UncheckedIOException("Cannot read translations/", exception);
		}
	}

	private SharedChanges changes(PendingChanges pending, String author) {
		Instant now = Instant.now();
		List<SharedMessage> messages = new ArrayList<>();
		List<SharedChanges.MessageKey> removed = new ArrayList<>(pending.getRemovedMessages());
		List<SharedRule> rules = new ArrayList<>();

		pending.getMessages().forEach((id, text) -> {
			if (!isRemote(id, text.getText())) {
				messages.add(new SharedMessage(id.getLanguage(), id.getKey(), text.getFile(), text.getText(), author, now));
				return;
			}

			// A message set back to the remote text is no longer a change of the network's.
			if (isShared(id)) removed.add(id);
		});
		pending.getRules().forEach((path, text) -> rules.add(new SharedRule(path, text, author, now)));

		return new SharedChanges(messages, removed, rules, pending.getRemovedRules());
	}

	private boolean isRemote(SharedChanges.MessageKey id, String text) {
		return remote.text(id.getLanguage(), id.getKey())
				.filter(text::equals)
				.isPresent();
	}

	private boolean isShared(SharedChanges.MessageKey id) {
		return snapshot.getMessages().stream()
				.anyMatch(message -> message.getLanguage().equals(id.getLanguage()) && message.getKey().equals(id.getKey()));
	}
}
