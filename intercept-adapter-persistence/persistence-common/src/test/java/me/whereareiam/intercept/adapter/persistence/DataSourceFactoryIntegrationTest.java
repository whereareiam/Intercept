package me.whereareiam.intercept.adapter.persistence;

import com.zaxxer.hikari.HikariDataSource;
import me.whereareiam.intercept.adapter.persistence.testing.ServerCertificate;
import me.whereareiam.intercept.adapter.persistence.testing.TestDatabase;
import me.whereareiam.intercept.persistence.database.config.Persistence;
import me.whereareiam.intercept.persistence.database.type.DatabaseEncryption;
import me.whereareiam.intercept.persistence.database.type.DatabaseType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.testcontainers.containers.Container.ExecResult;
import org.testcontainers.containers.JdbcDatabaseContainer;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Connects to each kind of server. The shared ones show a certificate that Java trusts and that names
 * {@code localhost}.
 */
@Tag("integration")
class DataSourceFactoryIntegrationTest {
	@TempDir
	Path folder;

	/**
	 * MySQL remembers a password it has seen, and Testcontainers signs in first. After it has forgotten, as after each
	 * of its starts, the driver has to ask for the server's key.
	 */
	@Test
	void mySqlsDefaultLoginNeedsNoSetting() throws Exception {
		JdbcDatabaseContainer<?> server = TestDatabase.MYSQL.container();
		ExecResult forgotten = server.execInContainer("mysql", "-uroot", "-p" + server.getPassword(), "-e", "FLUSH PRIVILEGES");
		assertEquals(0, forgotten.getExitCode(), forgotten.getStderr());

		assertFalse(isEncrypted(TestDatabase.MYSQL.persistence()));
	}

	@ParameterizedTest
	@CsvSource({
			"MYSQL, NONE, false", "MYSQL, UNVERIFIED, true", "MYSQL, VERIFIED, true",
			"MARIADB, NONE, false", "MARIADB, UNVERIFIED, true", "MARIADB, VERIFIED, true",
			"POSTGRES, NONE, false", "POSTGRES, UNVERIFIED, true", "POSTGRES, VERIFIED, true"
	})
	void aConnectionIsEncryptedAsConfigured(TestDatabase server, DatabaseEncryption encryption, boolean encrypted) throws SQLException {
		assertEquals(encrypted, isEncrypted(encrypted(server.persistence(), encryption)));
	}

	@ParameterizedTest
	@EnumSource(value = TestDatabase.class, names = {"MYSQL", "MARIADB", "POSTGRES"})
	void onlyVerifiedRefusesACertificateOfAnotherHost(TestDatabase server) throws SQLException {
		Persistence persistence = server.persistence();
		persistence.setHost("127.0.0.1");

		assertTrue(isEncrypted(encrypted(persistence, DatabaseEncryption.UNVERIFIED)));
		assertThrows(SQLException.class, () -> isEncrypted(encrypted(persistence, DatabaseEncryption.VERIFIED)));
	}

	// MariaDB is left out: it proves a certificate nobody knows with the user's password.
	@ParameterizedTest
	@EnumSource(value = TestDatabase.class, names = {"MYSQL", "POSTGRES"})
	void onlyVerifiedRefusesACertificateJavaDoesNotTrust(TestDatabase kind) throws Exception {
		try (JdbcDatabaseContainer<?> server = kind.create(ServerCertificate.create(folder))) {
			server.start();
			Persistence persistence = kind.persistence(server);

			assertTrue(isEncrypted(encrypted(persistence, DatabaseEncryption.UNVERIFIED)));
			assertThrows(SQLException.class, () -> isEncrypted(encrypted(persistence, DatabaseEncryption.VERIFIED)));
		}
	}

	@ParameterizedTest
	@CsvSource({"MYSQL, ?sslMode=trust", "MARIADB, ?sslMode=trust", "POSTGRES, ?sslmode=require"})
	void anOptionNamedWithTheDatabaseWins(TestDatabase server, String option) throws SQLException {
		Persistence persistence = server.persistence();
		persistence.setDatabase(persistence.getDatabase() + option);

		assertTrue(isEncrypted(persistence));
	}

	private static Persistence encrypted(Persistence persistence, DatabaseEncryption encryption) {
		persistence.setEncryption(encryption);

		return persistence;
	}

	private boolean isEncrypted(Persistence persistence) throws SQLException {
		persistence.getPool().setConnectionTimeout(5_000);
		String query = persistence.getType() == DatabaseType.POSTGRES
				? "SELECT CASE WHEN ssl THEN 'yes' ELSE '' END FROM pg_stat_ssl WHERE pid = pg_backend_pid()"
				: "SHOW SESSION STATUS WHERE Variable_name = 'Ssl_cipher'";

		try (HikariDataSource pool = DataSourceFactory.create(persistence, folder);
			 Connection connection = pool.getConnection();
			 Statement statement = connection.createStatement();
			 ResultSet row = statement.executeQuery(query)) {
			assertTrue(row.next());

			return !row.getString(row.getMetaData().getColumnCount()).isEmpty();
		}
	}
}
