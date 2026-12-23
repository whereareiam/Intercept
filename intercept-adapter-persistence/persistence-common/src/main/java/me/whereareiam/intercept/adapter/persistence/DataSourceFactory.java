package me.whereareiam.intercept.adapter.persistence;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.intercept.persistence.database.config.Persistence;
import me.whereareiam.intercept.persistence.database.type.DatabaseEncryption;
import me.whereareiam.intercept.persistence.database.type.DatabaseType;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

/**
 * Builds the connection pool for the configured database.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class DataSourceFactory {
	/**
	 * Builds a pool. It connects lazily, so a database that is down when the server starts is retried.
	 *
	 * @param persistence the configuration
	 * @param dataPath    Intercept's folder, which file databases are relative to
	 * @return the pool
	 */
	static @NotNull HikariDataSource create(@NotNull Persistence persistence, @NotNull Path dataPath) {
		return new HikariDataSource(config(persistence, dataPath));
	}

	static @NotNull HikariConfig config(@NotNull Persistence persistence, @NotNull Path dataPath) {
		HikariConfig config = new HikariConfig();
		config.setPoolName("Intercept");
		config.setJdbcUrl(url(persistence, dataPath));
		config.setDriverClassName(driver(persistence.getType()));
		if (isServer(persistence.getType())) {
			config.setUsername(persistence.getUsername());
			config.setPassword(persistence.getPassword());
		}

		config.setDataSourceProperties(encryption(persistence));

		Persistence.Pool pool = persistence.getPool();
		config.setMaximumPoolSize(pool.getMaximumSize());
		config.setMinimumIdle(pool.getMinimumIdle());
		config.setConnectionTimeout(pool.getConnectionTimeout());
		config.setInitializationFailTimeout(-1);

		return config;
	}

	/**
	 * Tells the driver how to encrypt. A server's driver is always told, because left alone MariaDB's asks for a verified
	 * certificate and PostgreSQL's takes what the server offers. An option written after the database's name is part of
	 * the URL, which both drivers prefer over these.
	 *
	 * @param persistence the configuration
	 * @return the driver's options; none for a file
	 */
	static @NotNull Properties encryption(@NotNull Persistence persistence) {
		Properties options = new Properties();
		options.putAll(switch (persistence.getType()) {
			case SQLITE, H2 -> Map.of();
			case MYSQL -> mysqlEncryption(persistence.getEncryption());
			case POSTGRES -> postgresEncryption(persistence.getEncryption());
		});

		return options;
	}

	private static Map<String, String> mysqlEncryption(DatabaseEncryption encryption) {
		return switch (encryption) {
			// MySQL's default login encrypts the password with a key of the server, which the driver asks for only if allowed.
			case NONE -> Map.of("sslMode", "disable", "allowPublicKeyRetrieval", "true");
			case UNVERIFIED -> Map.of("sslMode", "trust");
			case VERIFIED -> Map.of("sslMode", "verify-full");
		};
	}

	private static Map<String, String> postgresEncryption(DatabaseEncryption encryption) {
		return switch (encryption) {
			case NONE -> Map.of("sslmode", "disable");
			case UNVERIFIED -> Map.of("sslmode", "require");
			// Without the factory the driver trusts a file in the user's home instead of the certificates Java trusts.
			case VERIFIED -> Map.of("sslmode", "verify-full", "sslfactory", "org.postgresql.ssl.DefaultJavaSSLFactory");
		};
	}

	/**
	 * Describes where the database is, without credentials.
	 *
	 * @param persistence the configuration
	 * @param dataPath    Intercept's folder
	 * @return a description for the log
	 */
	static @NotNull String describe(@NotNull Persistence persistence, @NotNull Path dataPath) {
		return isServer(persistence.getType())
				? persistence.getHost() + ":" + persistence.getPort() + "/" + persistence.getDatabase()
				: dataPath.resolve(persistence.getFile()).toString();
	}

	static @NotNull String url(@NotNull Persistence persistence, @NotNull Path dataPath) {
		String server = persistence.getHost() + ":" + persistence.getPort() + "/" + persistence.getDatabase();
		Path file = dataPath.resolve(persistence.getFile()).toAbsolutePath();

		return switch (persistence.getType()) {
			case SQLITE -> "jdbc:sqlite:" + file;
			case H2 -> "jdbc:h2:file:" + file;
			case MYSQL -> "jdbc:mariadb://" + server;
			case POSTGRES -> "jdbc:postgresql://" + server;
		};
	}

	/**
	 * Names the group of libraries that holds a database's driver, as this module's build file declares it.
	 *
	 * @param type the database
	 * @return the group to load before a pool is built
	 */
	static @NotNull String libraries(@NotNull DatabaseType type) {
		return switch (type) {
			case SQLITE -> "sqlite";
			case H2 -> "h2";
			case MYSQL -> "mysql";
			case POSTGRES -> "postgres";
		};
	}

	private static String driver(DatabaseType type) {
		return switch (type) {
			case SQLITE -> "org.sqlite.JDBC";
			case H2 -> "org.h2.Driver";
			case MYSQL -> "org.mariadb.jdbc.Driver";
			case POSTGRES -> "org.postgresql.Driver";
		};
	}

	private static boolean isServer(DatabaseType type) {
		return type == DatabaseType.MYSQL || type == DatabaseType.POSTGRES;
	}
}
