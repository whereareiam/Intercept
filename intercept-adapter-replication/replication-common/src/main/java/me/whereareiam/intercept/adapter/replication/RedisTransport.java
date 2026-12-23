package me.whereareiam.intercept.adapter.replication;

import me.whereareiam.intercept.replication.transport.Replication;
import me.whereareiam.intercept.replication.transport.ReplicationTransport;
import me.whereareiam.intercept.replication.transport.exception.TransportException;
import org.jetbrains.annotations.NotNull;
import redis.clients.jedis.ConnectionPool;
import redis.clients.jedis.ConnectionPoolConfig;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisClientConfig;
import redis.clients.jedis.JedisPubSub;
import redis.clients.jedis.exceptions.JedisException;

import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * Sends and receives through a Redis channel.
 */
public final class RedisTransport implements ReplicationTransport {
	private static final long RECONNECT_MILLIS = 2_000;

	private final ConnectionPool connections;
	private final String channel;
	private final Logger logger;
	private volatile boolean closed;
	private volatile JedisPubSub subscription;
	private Thread receiver;

	public RedisTransport(@NotNull Replication replication, @NotNull Logger logger) {
		HostAndPort server = new HostAndPort(replication.getHost(), replication.getPort());
		this.connections = new ConnectionPool(server, clientConfig(replication), poolConfig());
		this.channel = replication.getChannel();
		this.logger = logger;
	}

	@Override
	public void send(@NotNull String message) {
		try (Jedis redis = connect()) {
			redis.publish(channel, message);
		} catch (JedisException failure) {
			throw new TransportException("Cannot send to the channel " + channel + " of Redis", failure);
		}
	}

	@Override
	public synchronized void receive(@NotNull Consumer<String> receiver) {
		if (this.receiver != null) throw new IllegalStateException("The transport is already receiving");

		this.receiver = Thread.ofPlatform()
				.daemon()
				.name("Intercept replication")
				.start(() -> listen(receiver));
	}

	@Override
	public void close() {
		closed = true;

		JedisPubSub current = subscription;
		if (current != null && current.isSubscribed()) current.unsubscribe();
		if (receiver != null) receiver.interrupt();
		connections.close();
	}

	/**
	 * Publishing and subscribing need nothing of a newer protocol, so the connection keeps the one the server starts
	 * with: every version of Redis, and every server that speaks like it, is reached the same way.
	 *
	 * <p>An encrypted connection uses Java's own TLS context. The {@code SslOptions} Jedis recommends make another one,
	 * without the key store Java was given, and a Redis that asks for the client's certificate would refuse it.</p>
	 */
	@SuppressWarnings("deprecation")
	static @NotNull JedisClientConfig clientConfig(@NotNull Replication replication) {
		return DefaultJedisClientConfig.builder()
				.connectionTimeoutMillis(replication.getTimeout())
				.socketTimeoutMillis(replication.getTimeout())
				.password(replication.getPassword().isEmpty() ? null : replication.getPassword())
				.ssl(replication.isSsl())
				.serverDefaultProtocol()
				.build();
	}

	// A connection can be closed while nobody uses it, such as when Redis restarts, and what is sent on it is lost. So it
	// has to answer before it is used.
	private static ConnectionPoolConfig poolConfig() {
		ConnectionPoolConfig config = new ConnectionPoolConfig();
		config.setTestOnBorrow(true);

		return config;
	}

	private Jedis connect() {
		return new Jedis(connections.getResource());
	}

	private void listen(Consumer<String> receiver) {
		while (!closed) {
			try (Jedis redis = connect()) {
				JedisPubSub pubSub = new JedisPubSub() {
					@Override
					public void onMessage(String channel, String message) {
						receiver.accept(message);
					}
				};
				subscription = pubSub;
				redis.subscribe(pubSub, channel);
			} catch (JedisException failure) {
				if (closed) return;
				logger.warning("Lost the connection to Redis, reconnecting: " + failure.getMessage());
			}

			if (!pause()) return;
		}
	}

	private boolean pause() {
		try {
			Thread.sleep(RECONNECT_MILLIS);
			return true;
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			return false;
		}
	}
}
