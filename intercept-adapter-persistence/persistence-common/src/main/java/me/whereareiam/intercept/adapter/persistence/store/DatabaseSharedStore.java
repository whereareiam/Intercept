package me.whereareiam.intercept.adapter.persistence.store;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.dialectica.Dialectica;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityRowMapper;
import me.whereareiam.intercept.adapter.persistence.entity.RevisionEntity;
import me.whereareiam.intercept.adapter.persistence.entity.SharedMessageEntity;
import me.whereareiam.intercept.adapter.persistence.entity.SharedRuleEntity;
import me.whereareiam.intercept.model.shared.SharedChanges;
import me.whereareiam.intercept.model.shared.SharedMessage;
import me.whereareiam.intercept.model.shared.SharedRule;
import me.whereareiam.intercept.model.shared.SharedSnapshot;
import me.whereareiam.intercept.persistence.SharedStore;
import me.whereareiam.intercept.persistence.database.DatabaseService;
import org.jdbi.v3.core.Handle;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Keeps what the network shares in three tables. A publication changes rows and raises the revision in one
 * transaction, so an instance that reads the new revision reads all of its rows.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class DatabaseSharedStore implements SharedStore {
	private final @NotNull DatabaseService database;

	@Override
	public @NotNull SharedSnapshot load() {
		return StoreAccess.get("read the shared messages", () -> database.jdbi().inTransaction(this::snapshot));
	}

	@Override
	public long revision() {
		return StoreAccess.get("read the revision of the shared messages", () -> database.jdbi().withHandle(this::revision));
	}

	@Override
	public long apply(@NotNull SharedChanges changes) {
		if (changes.isEmpty()) return revision();

		return StoreAccess.get(
				"store changes of the shared messages",
				() -> database.jdbi().inTransaction(handle -> apply(handle, changes))
		);
	}

	private SharedSnapshot snapshot(Handle handle) {
		long revision = revision(handle);
		List<SharedMessage> messages = handle.createQuery("SELECT * FROM " + SharedMessageEntity.TABLE)
				.map(new EntityRowMapper<>(Dialectica.entity(SharedMessageEntity.class)))
				.stream()
				.map(DatabaseSharedStore::message)
				.toList();
		List<SharedRule> rules = handle.createQuery("SELECT * FROM " + SharedRuleEntity.TABLE)
				.map(new EntityRowMapper<>(Dialectica.entity(SharedRuleEntity.class)))
				.stream()
				.map(DatabaseSharedStore::rule)
				.toList();

		return new SharedSnapshot(revision, messages, rules);
	}

	private long apply(Handle handle, SharedChanges changes) {
		// Raising the revision first locks its row, so publications from two servers queue behind each other.
		handle.createUpdate("UPDATE " + RevisionEntity.TABLE + " SET revision = revision + 1, changed_at = :at WHERE name = :name")
				.bind("at", System.currentTimeMillis())
				.bind("name", RevisionEntity.SHARED)
				.execute();

		applyMessages(database.access(SharedMessageEntity.class).on(handle), changes);
		applyRules(database.access(SharedRuleEntity.class).on(handle), changes);

		return revision(handle);
	}

	private long revision(Handle handle) {
		return database.access(RevisionEntity.class).on(handle)
				.find(RevisionEntity.SHARED)
				.map(RevisionEntity::getRevision)
				.orElse(0L);
	}

	private static void applyMessages(EntityAccess<SharedMessageEntity> messages, SharedChanges changes) {
		for (SharedChanges.MessageKey removed : changes.getRemovedMessages())
			messages.delete(removed.getLanguage().toLanguageTag(), removed.getKey());

		messages.upsertAll(changes.getMessages().stream().map(DatabaseSharedStore::entity).toList());
	}

	private static void applyRules(EntityAccess<SharedRuleEntity> rules, SharedChanges changes) {
		for (String removed : changes.getRemovedRules()) rules.delete(removed);

		rules.upsertAll(changes.getRules().stream().map(DatabaseSharedStore::entity).toList());
	}

	private static SharedMessage message(SharedMessageEntity entity) {
		return new SharedMessage(
				Locale.forLanguageTag(entity.getLanguage()),
				entity.getMessageKey(),
				entity.getFile(),
				entity.getText(),
				entity.getAuthor(),
				Instant.ofEpochMilli(entity.getChangedAt())
		);
	}

	private static SharedRule rule(SharedRuleEntity entity) {
		return new SharedRule(entity.getPath(), entity.getContent(), entity.getAuthor(), Instant.ofEpochMilli(entity.getChangedAt()));
	}

	private static SharedMessageEntity entity(SharedMessage message) {
		return new SharedMessageEntity(
				message.getLanguage().toLanguageTag(),
				message.getKey(),
				message.getFile(),
				message.getText(),
				message.getAuthor(),
				message.getChangedAt().toEpochMilli()
		);
	}

	private static SharedRuleEntity entity(SharedRule rule) {
		return new SharedRuleEntity(rule.getPath(), rule.getContent(), rule.getAuthor(), rule.getChangedAt().toEpochMilli());
	}
}
