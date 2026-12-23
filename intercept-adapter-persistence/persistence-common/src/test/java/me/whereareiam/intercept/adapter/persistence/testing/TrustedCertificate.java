package me.whereareiam.intercept.adapter.persistence.testing;

import org.jetbrains.annotations.NotNull;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The server certificate Java trusts while the tests run on database servers.
 * <p>
 * Java reads the certificates it trusts once, at its first encrypted connection, which may be one of Testcontainers.
 * So the certificate is created and trusted when the test process starts.
 */
public final class TrustedCertificate implements LauncherSessionListener {
	static final String SERVERS_PROPERTY = "intercept.test.databaseServers";
	private static final String PASSWORD = "intercept";
	private static ServerCertificate certificate;

	/**
	 * Returns the certificate Java trusts.
	 *
	 * @return the certificate
	 */
	public static @NotNull ServerCertificate get() {
		if (certificate == null) throw new IllegalStateException("Only integrationTest has a trusted certificate");

		return certificate;
	}

	@Override
	public void launcherSessionOpened(LauncherSession session) {
		if (!Boolean.getBoolean(SERVERS_PROPERTY)) return;

		try {
			Path folder = Files.createTempDirectory("intercept-certificate-");
			Path trustStore = folder.resolve("trusted.p12");
			certificate = ServerCertificate.create(folder);
			certificate.writeTrustStore(trustStore, PASSWORD);

			// Java deletes them in reverse order, so the folder is empty by its turn.
			folder.toFile().deleteOnExit();
			folder.resolve("server.p12").toFile().deleteOnExit();
			trustStore.toFile().deleteOnExit();

			System.setProperty("javax.net.ssl.trustStore", trustStore.toString());
			System.setProperty("javax.net.ssl.trustStorePassword", PASSWORD);
		} catch (Exception e) {
			throw new IllegalStateException("Cannot create the certificate the tests trust", e);
		}
	}
}
