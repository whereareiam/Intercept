package me.whereareiam.intercept.common.translation;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import me.whereareiam.intercept.config.Settings;
import me.whereareiam.semantica.source.http.Bundle;
import me.whereareiam.semantica.source.http.Manifest;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The web server of a translations repository, on this machine: the bundles of one product and their manifest.
 */
public final class BundleServer implements AutoCloseable {
	private static final String PRODUCT = "network";

	private final Map<String, byte[]> files = new HashMap<>();
	private final HttpServer server;

	public BundleServer(@NotNull Map<Locale, Map<String, String>> bundles) throws IOException {
		this(bundles, Map.of());
	}

	public BundleServer(@NotNull Map<Locale, Map<String, String>> bundles, @NotNull Map<String, String> palette) throws IOException {
		Map<Locale, String> hashes = new HashMap<>();
		bundles.forEach((language, messages) -> {
			byte[] bundle = Bundle.write(messages);
			files.put("/" + Manifest.path(PRODUCT, language), bundle);
			hashes.put(language, Bundle.hash(bundle));
		});
		files.put("/manifest.json", new Manifest("1", Locale.ENGLISH, palette, Map.of(PRODUCT, hashes)).write());

		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", this::answer);
		server.start();
	}

	/**
	 * Returns the settings that download these bundles.
	 *
	 * @return the {@code remote} part of {@code settings.yml}
	 */
	public @NotNull Settings.Remote settings() {
		Settings.Remote remote = new Settings.Remote();
		remote.setEnabled(true);
		remote.setUrl("http://127.0.0.1:" + server.getAddress().getPort());
		remote.setProduct(PRODUCT);

		return remote;
	}

	@Override
	public void close() {
		server.stop(0);
	}

	private void answer(HttpExchange exchange) throws IOException {
		byte[] file = files.get(exchange.getRequestURI().getPath());
		try (exchange) {
			exchange.sendResponseHeaders(file == null ? 404 : 200, file == null ? -1 : file.length);
			if (file != null) exchange.getResponseBody().write(file);
		}
	}
}
