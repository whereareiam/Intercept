package me.whereareiam.intercept.adapter.replication;

import me.whereareiam.intercept.replication.transport.Replication;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisClientConfig;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedisTransportTest {
	@Test
	void anEncryptedConnectionShowsTheCertificateJavaWasGiven() {
		Replication replication = new Replication();
		replication.setSsl(true);

		JedisClientConfig config = RedisTransport.clientConfig(replication);

		assertTrue(config.isSsl());
		// Options of Jedis would replace Java's own TLS context, which holds that certificate.
		assertNull(config.getSslOptions());
	}

	@Test
	void aTransportConnectsOnlyOnceItIsUsed() throws IOException {
		try (ServerSocket redis = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			redis.setSoTimeout(200);
			Replication replication = new Replication();
			replication.setHost(redis.getInetAddress().getHostAddress());
			replication.setPort(redis.getLocalPort());

			// Waiting for a Redis that does not answer would hold up the start of the server.
			try (RedisTransport ignored = new RedisTransport(replication, Logger.getAnonymousLogger())) {
				assertThrows(SocketTimeoutException.class, redis::accept);
			}
		}
	}
}
