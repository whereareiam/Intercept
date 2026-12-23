---
title: Several servers
description: Share messages, rules and language choices between servers and proxies.
---

On a network, every server and proxy that runs Intercept uses the same database. Redis is optional and makes
changes arrive at once.

## Set up

1. Create a PostgreSQL, MySQL or MariaDB database that every server can reach.
2. On every server, set it in `persistence.yml`:

   ```yaml
   type: POSTGRES
   host: db.internal
   port: 5432
   database: intercept
   username: intercept
   password: secret
   ```

3. Optionally, turn on Redis in `replication.yml` on every server, with the same `channel`:

   ```yaml
   enabled: true
   host: redis.internal
   port: 6379
   ```

4. Give each server its own `instance` name in `settings.yml`, so the log tells them apart.

## Encrypt the connection to the database

`encryption` in `persistence.yml` says how Intercept connects to the database server:

| `encryption` | Connection | Use it when |
| --- | --- | --- |
| `NONE` (default) | not encrypted | the database is on the same machine or in a network you trust |
| `UNVERIFIED` | encrypted, with any certificate | the server insists on encryption, but its certificate cannot be checked |
| `VERIFIED` | encrypted, with a certificate that is checked | the connection crosses a network you do not control |

`UNVERIFIED` keeps others from reading along, but does not notice when another server pretends to be yours.

`VERIFIED` needs a certificate that Java trusts and that names `host`. Java trusts the public certificate authorities by
itself. If your database uses a certificate of its own, or of your hosting provider, put that certificate in a Java trust
store and name the store in the server's start command, with `-Djavax.net.ssl.trustStore` and
`-Djavax.net.ssl.trustStorePassword`. Java then trusts the certificates of that store instead of the public ones, for
everything the server does. MariaDB 11.4 and newer needs no trust store: it proves its certificate with the user's
password.

## What is shared

| What | Without Redis | With Redis |
| --- | --- | --- |
| a published message or rule | every server finds it within `revisionPoll` (30 seconds by default) | at once |
| a player's language | the next time they join a server | at once, on every server they are on |
| `/intercept reload --everywhere` | only this server reloads | every server reloads |

Each server keeps working when Redis is down; it falls back to polling the database.

## Proxies and the servers behind them

Run Intercept on the proxy and on the servers behind it. The proxy translates what it sends itself and, with
PacketEvents, messages passing through it; each server translates its own. Both read the same choices and
messages from the database.
