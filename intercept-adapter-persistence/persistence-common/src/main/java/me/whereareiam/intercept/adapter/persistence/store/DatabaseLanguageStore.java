package me.whereareiam.intercept.adapter.persistence.store;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.intercept.adapter.persistence.entity.LanguageEntity;
import me.whereareiam.intercept.adapter.persistence.entity.LanguageEntityColumns;
import me.whereareiam.intercept.language.LanguageStore;
import me.whereareiam.intercept.language.model.StoredLanguages;
import me.whereareiam.intercept.persistence.database.DatabaseService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * Keeps players' languages in one table, a row per player. A write only changes the column of its own language.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class DatabaseLanguageStore implements LanguageStore {
	private final @NotNull DatabaseService database;

	@Override
	public @NotNull StoredLanguages find(@NotNull UUID uniqueId) {
		return StoreAccess.get("read the languages of " + uniqueId, () -> languages()
				.find(uniqueId)
				.map(entity -> new StoredLanguages(
						locale(entity.getChosenLanguage()),
						locale(entity.getReportedLanguage())
				))
				.orElse(StoredLanguages.NONE));
	}

	@Override
	public void saveChoice(@NotNull UUID uniqueId, @NotNull Locale language) {
		LanguageEntity entity = new LanguageEntity(uniqueId, language.toLanguageTag(), null, System.currentTimeMillis());

		StoreAccess.run("store the language " + uniqueId + " chose", () -> languages()
				.upsert(entity, LanguageEntityColumns.CHOSEN_LANGUAGE, LanguageEntityColumns.CHANGED_AT));
	}

	@Override
	public void deleteChoice(@NotNull UUID uniqueId) {
		StoreAccess.run("remove the language " + uniqueId + " chose", () -> languages()
				.update(uniqueId)
				.set(LanguageEntityColumns.CHOSEN_LANGUAGE, null)
				.set(LanguageEntityColumns.CHANGED_AT, System.currentTimeMillis())
				.execute());
	}

	@Override
	public void saveReported(@NotNull UUID uniqueId, @NotNull Locale language) {
		LanguageEntity entity = new LanguageEntity(uniqueId, null, language.toLanguageTag(), System.currentTimeMillis());

		StoreAccess.run("store the language the game of " + uniqueId + " has", () -> languages()
				.upsert(entity, LanguageEntityColumns.REPORTED_LANGUAGE, LanguageEntityColumns.CHANGED_AT));
	}

	private EntityAccess<LanguageEntity> languages() {
		return database.access(LanguageEntity.class);
	}

	private static @Nullable Locale locale(@Nullable String tag) {
		return tag == null ? null : Locale.forLanguageTag(tag);
	}
}
