package me.whereareiam.intercept.adapter.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.whereareiam.dialectica.entity.annotation.Id;
import me.whereareiam.dialectica.entity.annotation.Length;
import me.whereareiam.dialectica.entity.annotation.Nullable;
import me.whereareiam.dialectica.entity.annotation.Table;

import java.util.UUID;

/**
 * The languages of a player: the one they chose and the one their client reported last, either of which can be missing.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(LanguageEntity.TABLE)
public class LanguageEntity {
	public static final String TABLE = "intercept_language";
	public static final String CHOSEN = "chosen_language";
	public static final String REPORTED = "reported_language";
	public static final String CHANGED_AT = "changed_at";

	@Id
	private UUID uniqueId;
	@Nullable
	@Length(35)
	private String chosenLanguage;
	@Nullable
	@Length(35)
	private String reportedLanguage;
	private long changedAt;
}
