package me.whereareiam.intercept.adapter.persistence;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.intercept.persistence.database.Persistence;
import me.whereareiam.intercept.persistence.database.type.DatabaseType;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * The databases store tests run on: H2 and SQLite always, and MariaDB and PostgreSQL in containers when
 * {@code intercept.test.databaseServers} is set, as {@code integrationTest} does.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TestDatabases {
	private static final Map<DatabaseType, JdbcDatabaseContainer<?>> SERVERS = new EnumMap<>(DatabaseType.class);

	/**
	 * Lists the databases to run on.
	 *
	 * @return their types
	 */
	public static Stream<DatabaseType> types() {
		if (Boolean.getBoolean("intercept.test.databaseServers")) return Stream.of(DatabaseType.values());

		return Stream.of(DatabaseType.H2, DatabaseType.SQLITE);
	}

	/**
	 * Opens an empty database of a type, with Intercept's schema installed.
	 *
	 * @param type   the database
	 * @param folder a fresh folder for file databases
	 * @return the open database; stop it after the test
	 */
	public static DefaultDatabaseService open(DatabaseType type, Path folder) {
		Persistence persistence = switch (type) {
			case H2, SQLITE -> new Persistence();
			case MYSQL -> on(server(type, () -> new MariaDBContainer("mariadb:11.8")));
			case POSTGRES -> on(server(type, () -> new PostgreSQLContainer("postgres:17-alpine")));
		};
		persistence.setType(type);

		DefaultDatabaseService database = new DefaultDatabaseService(() -> persistence, folder, groups -> {
		}, Logger.getAnonymousLogger());
		database.initialize();
		if (SERVERS.containsKey(type)) clear(database);

		return database;
	}

	private static synchronized JdbcDatabaseContainer<?> server(
			DatabaseType type,
			Supplier<JdbcDatabaseContainer<?>> container
	) {
		return SERVERS.computeIfAbsent(type, ignored -> {
			JdbcDatabaseContainer<?> server = container.get();
			server.start();

			return server;
		});
	}

	private static Persistence on(JdbcDatabaseContainer<?> server) {
		Persistence persistence = new Persistence();
		persistence.setHost(server.getHost());
		persistence.setPort(server.getFirstMappedPort());
		persistence.setDatabase(server.getDatabaseName());
		persistence.setUsername(server.getUsername());
		persistence.setPassword(server.getPassword());

		return persistence;
	}

	// The server outlives a test, so each test starts from empty tables.
	private static void clear(DefaultDatabaseService database) {
		database.jdbi().useHandle(handle -> {
			handle.execute("DELETE FROM intercept_shared_message");
			handle.execute("DELETE FROM intercept_shared_rule");
			handle.execute("DELETE FROM intercept_language");
			handle.execute("UPDATE intercept_revision SET revision = 0");
		});
	}
}
