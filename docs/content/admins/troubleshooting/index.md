---
title: Troubleshooting
description: Symptoms, their causes, and what to check.
---

## A player sees a key, such as `essentials.motd`, instead of a text

No layer has the key in any language. Check the file's path: `translations/en/essentials.yml` with `motd:` gives
`essentials.motd`, while `translations/essentials.yml`, directly in the folder, is not read. A file must sit inside a
language folder.

## Intercept does not start, and the log says the database accepts only secure connections

The database server insists on encryption, while `encryption` in `persistence.yml` is `NONE`. MySQL and MariaDB call it
`insecure transport`, PostgreSQL `no encryption`. Set `UNVERIFIED` or `VERIFIED`, see
[Several servers](../guides/network/index.md#encrypt-the-connection-to-the-database).

## A published text does not appear on another server

- Check that both servers use the same database in `persistence.yml`.
- Without Redis, wait for `revisionPoll`.
- The other server may have the key in `translations/local/`, which wins over the network's text there.

## A player sees the language of their game although they chose another

The database could not be reached when they joined. Their login then takes about ten seconds longer, and the log has
an error of Intercept from that moment. Once the database is back, they see their language when they join again.

## `/language` says a language is not available

Add it to `languages` in `settings.yml` and restart.

## Marked messages are not translated on Paper or Velocity

PacketEvents must be installed: Paper refuses to start Intercept without it, and Velocity starts Intercept but then
translates only the reasons plugins refuse a login with. Check that the kind of message is on in `interception.yml`
and that the marker matches its `marker`.

## A warning such as `markup de intercept.language.chosen ... lacks [gray, white]`

A translation uses other formatting tags than the English text. It is shown as written; the warning helps
translators keep messages alike.
