package me.whereareiam.intercept.adapter.persistence.connection;

import com.zaxxer.hikari.HikariConfig;
import me.whereareiam.intercept.persistence.database.DatabaseType;
import me.whereareiam.intercept.persistence.database.Persistence;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
	void aMySqlConnectionIsNotEncryptedAndKeepsOptionsNamedWithTheDatabase() {
		Persistence persistence = new Persistence();
		persistence.setType(DatabaseType.MYSQL);
		persistence.setPort(3306);
		persistence.setDatabase("intercept?allowPublicKeyRetrieval=true");

		HikariConfig config = DataSourceFactory.config(persistence, Path.of("/srv"));

		assertEquals("jdbc:mariadb://localhost:3306/intercept?allowPublicKeyRetrieval=true", config.getJdbcUrl());
		assertEquals("disable", config.getDataSourceProperties().getProperty("sslMode"));
	}
}
