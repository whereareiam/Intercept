---
title: Translating other plugins
description: Translate system messages of plugins that only send text.
---

Plugins built for Intercept send keys, which Intercept translates. Older plugins send finished English text. For
those, Intercept looks at each system message on its way to the player, in chat, in the action bar and in the
reason of a kick or a refused login, and translates it in two ways. Messages players write in chat are never changed.

## Markers

A plugin whose messages you can edit can ask for a key with a marker in its text:

```text
<lang key="essentials.motd" player="Alice">
```

Intercept replaces the marker with the text of `essentials.motd` in the player's language, with `{player}` filled
in. Values without spaces need no quotes: `<lang key=essentials.motd player=Alice>`. The marker's shape is set per
kind of message in `interception.yml`.

## Rules

For text you cannot edit, a rule recognises the message and names the key that replaces it. Put rules into
`translations/rules/`, one file per plugin, and publish them like messages:

```yaml
# translations/rules/essentials.yml
no-permission:
  pattern: "You don't have permission: ([\\w.]+)"
  key: essentials.permission.missing
  arguments:
    permission: 1
  in: [chat, action-bar]
  priority: 10
  replace: match
```

- `pattern` is a regular expression matched against the message's plain text.
- `arguments` names the parts of the match: `1` is the first group, a name is a named group.
- `replace: match` replaces the matched part and keeps the rest; `whole` replaces the whole message.
- Rules with a higher `priority` are tried first; the first that matches wins. A message with a marker is not
  checked against rules.

A rule in `translations/local/rules/` with the same file and name replaces the network's rule on that server.

See [rule files](../../../configuration/rules/index.mdx) for every field.

## Bans and other refused logins

A player who may not join reads the reason in their language too, whether a ban, the whitelist, a full server or a
plugin refuses them. In a reason you write yourself, use a marker:

```text
/ban Alice <lang key=bans.griefing>
```

Alice's game shows its own line, "You are banned from this server", in the language of the game, and the reason below
it in the language Alice chose. Rules look at such a reason alone as well: `whole` replaces the reason, not the game's
line. On Paper, the text of the whitelist is yours to write too: it is `messages.whitelist` in `spigot.yml`.

A game tells its language only after the login. A player who never chose one with `/language` therefore reads the
reason in the language their game had when they last played, and someone who never played on the network in the
`defaultLanguage` of `settings.yml`.

On Velocity, some reasons are not in the player's language:

- A plugin can refuse a login before the proxy has checked the player's account. That reason is in `defaultLanguage`,
  whatever the player chose.
- The proxy's own refusals, such as the one of a player who is already connected, stay in the proxy's language.
