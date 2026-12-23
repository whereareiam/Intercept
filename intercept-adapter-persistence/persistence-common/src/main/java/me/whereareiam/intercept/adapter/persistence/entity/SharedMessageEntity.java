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
 * A message the network changed from the remote text.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(SharedMessageEntity.TABLE)
public class SharedMessageEntity {
	public static final String TABLE = "intercept_shared_message";

	@Id
	@Length(35)
	private @NotNull String language;
	@Id
	@Length(255)
	private @NotNull String messageKey;
	@Length(255)
	private @NotNull String file;
	private @NotNull String text;
	@Length(64)
	private @NotNull String author;
	private long changedAt;
}
