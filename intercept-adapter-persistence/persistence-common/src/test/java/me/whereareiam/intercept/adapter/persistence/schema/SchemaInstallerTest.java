package me.whereareiam.intercept.adapter.persistence.schema;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import me.whereareiam.dialectica.Dialectica;
import me.whereareiam.dialectica.entity.annotation.Id;
import me.whereareiam.dialectica.entity.annotation.Length;
import me.whereareiam.dialectica.entity.annotation.Table;
import me.whereareiam.dialectica.schema.ColumnDefinition;
import me.whereareiam.dialectica.schema.Schema;
import me.whereareiam.dialectica.schema.change.AddColumn;
import me.whereareiam.dialectica.schema.type.ColumnType;
import me.whereareiam.intercept.adapter.persistence.DefaultDatabaseService;
import me.whereareiam.intercept.adapter.persistence.TestDatabases;
import me.whereareiam.intercept.persistence.database.DatabaseSchema;
import me.whereareiam.intercept.persistence.database.type.DatabaseType;
import me.whereareiam.strata.adapter.database.connection.DatabaseContext;
import me.whereareiam.strata.migration.Migration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@Tag("database")
class SchemaInstallerTest {
	private static final String TABLE = "installer_note";
	private static final DatabaseSchema FIRST = new Notes(FirstNote.class, List.of());
	private static final DatabaseSchema LATER = new Notes(LaterNote.class, List.of(
			new Migration<>(1, "author", database -> Dialectica.on(database.getConnection()).apply(
					new AddColumn(TABLE, ColumnDefinition.builder("author", ColumnType.varchar(32)).build())
			))
	));

	@TempDir
	private Path folder;

	@ParameterizedTest
	@MethodSource("me.whereareiam.intercept.adapter.persistence.TestDatabases#types")
	void aLaterMigrationReachesAFilledDatabaseOnce(DatabaseType type) {
		DefaultDatabaseService database = TestDatabases.open(type, folder);
		try {
			database.install(FIRST);
			database.access(FirstNote.class).upsert(new FirstNote("kept", "text"));

			database.install(LATER);
			database.install(LATER);

			LaterNote kept = database.jdbi().withHandle(handle -> handle
					.createQuery("SELECT name, content, author FROM installer_note")
					.map((row, context) -> new LaterNote(row.getString(1), row.getString(2), row.getString(3)))
					.one());
			assertEquals("kept", kept.getName());
			assertEquals("text", kept.getContent());
			assertNull(kept.getAuthor());
			assertEquals(List.of(0, 1), database.jdbi().withHandle(handle -> handle
					.createQuery("SELECT version FROM strata_history WHERE stream = 'notes' ORDER BY version")
					.mapTo(Integer.class)
					.list()));
		} finally {
			database.shutdown();
		}
	}

	@RequiredArgsConstructor
	private static final class Notes implements DatabaseSchema {
		private final Class<?> entity;
		private final List<Migration<DatabaseContext>> steps;

		@Override
		public @NotNull String stream() {
			return "notes";
		}

		@Override
		public @NotNull Schema schema() {
			return Schema.of(Dialectica.entity(entity).table());
		}

		@Override
		public @NotNull List<Migration<DatabaseContext>> migrations() {
			return steps;
		}
	}

	@Getter
	@Setter
	@NoArgsConstructor
	@AllArgsConstructor
	@Table(TABLE)
	public static class FirstNote {
		@Id
		@Length(32)
		private @NotNull String name;
		@Length(32)
		private @NotNull String content;
	}

	@Getter
	@Setter
	@NoArgsConstructor
	@AllArgsConstructor
	@Table(TABLE)
	public static class LaterNote {
		@Id
		@Length(32)
		private @NotNull String name;
		@Length(32)
		private @NotNull String content;
		@Length(32)
		private @Nullable String author;
	}
}
