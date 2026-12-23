package me.whereareiam.intercept.adapter.persistence.testing;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Base64;

/**
 * A certificate a test server proves itself with. It is issued by itself for the host name {@code localhost}, so it
 * does not hold for {@code 127.0.0.1}.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class ServerCertificate {
	private static final String ALIAS = "server";
	private static final String PASSWORD = "intercept";

	private final KeyStore store;
	/**
	 * The certificate as PEM.
	 */
	@Getter
	private final @NotNull String certificate;
	/**
	 * The private key as PEM.
	 */
	@Getter
	private final @NotNull String key;

	/**
	 * Creates a certificate with the JDK's {@code keytool}.
	 *
	 * @param folder an empty folder for its key store
	 * @return the certificate
	 * @throws Exception if {@code keytool} fails
	 */
	public static @NotNull ServerCertificate create(@NotNull Path folder) throws Exception {
		Path file = folder.resolve("server.p12");
		Process keytool = new ProcessBuilder(
				Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
				"-genkeypair", "-alias", ALIAS, "-keyalg", "RSA", "-dname", "CN=localhost", "-ext", "san=dns:localhost",
				"-keystore", file.toString(), "-storetype", "PKCS12", "-storepass", PASSWORD
		).redirectErrorStream(true).start();
		String output = new String(keytool.getInputStream().readAllBytes());
		if (keytool.waitFor() != 0) throw new IOException("keytool failed: " + output);

		KeyStore store = KeyStore.getInstance("PKCS12");
		try (InputStream content = Files.newInputStream(file)) {
			store.load(content, PASSWORD.toCharArray());
		}

		return new ServerCertificate(
				store,
				pem("CERTIFICATE", store.getCertificate(ALIAS).getEncoded()),
				pem("PRIVATE KEY", store.getKey(ALIAS, PASSWORD.toCharArray()).getEncoded())
		);
	}

	/**
	 * Writes a trust store that holds this certificate alone.
	 *
	 * @param file     the file to write
	 * @param password the password to protect it with
	 * @throws IOException              if the file cannot be written
	 * @throws GeneralSecurityException if the certificate cannot be stored
	 */
	public void writeTrustStore(@NotNull Path file, @NotNull String password) throws IOException, GeneralSecurityException {
		KeyStore trusted = KeyStore.getInstance("PKCS12");
		trusted.load(null, null);
		trusted.setCertificateEntry(ALIAS, store.getCertificate(ALIAS));

		try (OutputStream content = Files.newOutputStream(file)) {
			trusted.store(content, password.toCharArray());
		}
	}

	private static String pem(String type, byte[] content) {
		String lines = Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(content);

		return "-----BEGIN " + type + "-----\n" + lines + "\n-----END " + type + "-----\n";
	}
}
