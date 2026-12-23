package me.whereareiam.intercept.adapter.persistence;

import com.zaxxer.hikari.HikariConfig;
import me.whereareiam.intercept.persistence.database.config.Persistence;
import me.whereareiam.intercept.persistence.database.type.DatabaseEncryption;
import me.whereareiam.intercept.persistence.database.type.DatabaseType;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataSourceFactoryTest {
	@Test
	void eachDatabaseGetsItsUrl() {
		Persistence persistence = new Persistence();
		persistence.setHost("db");
		persistence.setPort(5432);

		persistence.setType(DatabaseType.POSTGRES);
		assertEquals("jdbc:postgresql://db:5432/intercept", DataSourceFactory.url(persistence, Path.of("/srv")));

		persistence.setType(DatabaseType.MYSQL);
		assertEquals("jdbc:mariadb://db:5432/intercept", DataSourceFactory.url(persistence, Path.of("/srv")));

		persistence.setType(DatabaseType.SQLITE);
		assertEquals("jdbc:sqlite:/srv/intercept.db", DataSourceFactory.url(persistence, Path.of("/srv")));
	}

	@Test
	void optionsNamedWithTheDatabaseStayInTheUrl() {
		Persistence persistence = new Persistence();
		persistence.setType(DatabaseType.MYSQL);
		persistence.setPort(3306);
		persistence.setDatabase("intercept?sslMode=trust");

		assertEquals("jdbc:mariadb://localhost:3306/intercept?sslMode=trust", DataSourceFactory.url(persistence, Path.of("/srv")));
	}

	@Test
	void aFileHasNoEncryptionToConfigure() {
		Persistence persistence = new Persistence();
		persistence.setEncryption(DatabaseEncryption.VERIFIED);

		HikariConfig config = DataSourceFactory.config(persistence, Path.of("/srv"));

		assertTrue(config.getDataSourceProperties().isEmpty());
	}
}
