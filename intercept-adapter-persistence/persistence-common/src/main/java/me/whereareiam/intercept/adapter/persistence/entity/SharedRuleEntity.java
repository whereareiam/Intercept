package me.whereareiam.intercept.adapter.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.whereareiam.dialectica.entity.annotation.Id;
import me.whereareiam.dialectica.entity.annotation.Length;
import me.whereareiam.dialectica.entity.annotation.Table;
import org.jetbrains.annotations.NotNull;

/**
 * A shared file of interception rules, kept as the administrator wrote it.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(SharedRuleEntity.TABLE)
public class SharedRuleEntity {
	public static final String TABLE = "intercept_shared_rule";

	@Id
	@Length(255)
	private @NotNull String path;
	private @NotNull String content;
	@Length(64)
	private @NotNull String author;
	private long changedAt;
}
