package me.whereareiam.intercept.adapter.persistence.testing;

import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.adapter.persistence.DefaultDatabaseService;
import me.whereareiam.intercept.persistence.database.config.Persistence;
import me.whereareiam.intercept.persistence.database.type.DatabaseType;
import org.jetbrains.annotations.NotNull;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * The databases tests run on: H2 and SQLite always, and the servers in containers when
 * {@code intercept.test.databaseServers} is set, as {@code integrationTest} does. A server is started once and serves
 * every test of the process.
 */
@RequiredArgsConstructor
public enum TestDatabase {
	H2(DatabaseType.H2, false),
	SQLITE(DatabaseType.SQLITE, false),
	MYSQL(DatabaseType.MYSQL, true),
	MARIADB(DatabaseType.MYSQL, true),
	POSTGRES(DatabaseType.POSTGRES, true);

	private static final String CERTIFICATE = "/etc/intercept-server.crt";
	private static final String KEY = "/etc/intercept-server.key";
	private static final Map<String, String> DATA_IN_MEMORY = Map.of("/var/lib/mysql", "rw");
	// MySQL starts twice before it is ready, which takes long on a busy machine.
	private static final int STARTUP_SECONDS = 300;

	private final DatabaseType type;
	private final boolean server;
	private JdbcDatabaseContainer<?> container;

	/**
	 * Lists the databases to run on.
	 *
	 * @return the databases of this test run
	 */
	public static Stream<TestDatabase> available() {
		boolean servers = Boolean.getBoolean(TrustedCertificate.SERVERS_PROPERTY);

		return Arrays.stream(values()).filter(database -> servers || !database.server);
	}

	/**
	 * Opens the database empty, with Intercept's schema installed.
	 *
	 * @param folder a fresh folder for file databases
	 * @return the open database; stop it after the test
	 */
	public @NotNull DefaultDatabaseService open(@NotNull Path folder) {
		DefaultDatabaseService database = open(persistence(), folder);
		if (server) clear(database);

		return database;
	}

	/**
	 * Opens a database as an admin configured it.
	 *
	 * @param persistence the configuration
	 * @param folder      the folder of file databases
	 * @return the open database; stop it after the test
	 */
	public static @NotNull DefaultDatabaseService open(@NotNull Persistence persistence, @NotNull Path folder) {
		DefaultDatabaseService database = new DefaultDatabaseService(() -> persistence, folder, groups -> {
		}, Logger.getAnonymousLogger());
		database.initialize();

		return database;
	}

	/**
	 * Describes how to reach the database, with the defaults of {@code persistence.yml} otherwise.
	 *
	 * @return a configuration of its own for each call
	 */
	public @NotNull Persistence persistence() {
		if (server) return persistence(container());

		Persistence persistence = new Persistence();
		persistence.setType(type);

		return persistence;
	}

	/**
	 * Describes how to reach a server of this kind.
	 *
	 * @param container the running server
	 * @return a configuration of its own for each call
	 */
	public @NotNull Persistence persistence(@NotNull JdbcDatabaseContainer<?> container) {
		Persistence persistence = new Persistence();
		persistence.setType(type);
		persistence.setHost(container.getHost());
		persistence.setPort(container.getFirstMappedPort());
		persistence.setDatabase(container.getDatabaseName());
		persistence.setUsername(container.getUsername());
		persistence.setPassword(container.getPassword());

		return persistence;
	}

	/**
	 * Returns the server all tests share, which shows the {@link TrustedCertificate}.
	 *
	 * @return the running server
	 */
	public synchronized @NotNull JdbcDatabaseContainer<?> container() {
		if (container == null) {
			container = create(TrustedCertificate.get());
			container.start();
		}

		return container;
	}

	/**
	 * Creates a server of this kind that encrypts connections with a certificate.
	 *
	 * @param certificate the certificate it shows
	 * @return the server, not started
	 */
	public @NotNull JdbcDatabaseContainer<?> create(@NotNull ServerCertificate certificate) {
		JdbcDatabaseContainer<?> created = switch (this) {
			case MYSQL -> withCertificate(new MySQLContainer("mysql:8.4"));
			case MARIADB -> withCertificate(new MariaDBContainer("mariadb:11.8"));
			// PostgreSQL takes only a key that belongs to its own user, who runs this script before the server opens.
			case POSTGRES -> new PostgreSQLContainer("postgres:17-alpine").withCopyToContainer(Transferable.of("""
					cp %s "$PGDATA/server.crt"
					(umask 077 && cat %s > "$PGDATA/server.key")
					echo "ssl = on" >> "$PGDATA/postgresql.conf"
					""".formatted(CERTIFICATE, KEY)), "/docker-entrypoint-initdb.d/tls.sh");
			case H2, SQLITE -> throw new IllegalStateException(this + " is a file");
		};
		created.withCopyToContainer(Transferable.of(certificate.getCertificate()), CERTIFICATE);
		created.withCopyToContainer(Transferable.of(certificate.getKey()), KEY);

		return created;
	}

	// A test keeps nothing worth writing to a disk, and waiting for one takes most of the time these servers need.
	private static JdbcDatabaseContainer<?> withCertificate(JdbcDatabaseContainer<?> server) {
		server.withTmpFs(DATA_IN_MEMORY);
		server.withStartupTimeoutSeconds(STARTUP_SECONDS);
		server.withCommand(
				"--innodb-flush-log-at-trx-commit=0",
				"--ssl-cert=" + CERTIFICATE,
				"--ssl-key=" + KEY,
				"--ssl-ca=" + CERTIFICATE
		);

		return server;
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
