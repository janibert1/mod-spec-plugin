# ModSpec

A small Paper/Bukkit plugin that gives moderators a safe, self-contained way to
enter spectator mode and return to exactly where they left off. Built for
[Horizons SMP](https://github.com/janibert1), a semi-vanilla Paper server, so
staff can spectate/investigate without risking their inventory, position, or
accidentally teleporting around while "invisible" as a spectator.

## What it does

- **`/spec`** — Saves your current location, then switches you to
  `SPECTATOR` game mode. If you already have a stored return point, it tells
  you to `/norm` first instead of overwriting it.
- **`/norm`** — Teleports you back to the location you were at when you ran
  `/spec`, switches you back to `SURVIVAL`, and clears the stored return
  point. If the original world is no longer loaded/available, it keeps the
  saved point and lets you know.
- **Teleport lock while spectating**: while a player has an active `/spec`
  session, the plugin cancels any *command*, *plugin*, or *spectate-click*
  teleport (`PlayerTeleportEvent` with cause `COMMAND`, `PLUGIN`, or
  `SPECTATE`) for players with `modspec.use`, unless they also hold
  `modspec.bypass`. This stops a moderator from spectator-teleporting around
  (e.g. via `/tp`, warp plugins, or clicking a name in the spectator list)
  and losing track of their `/norm` return point. Natural teleports (portals,
  ender pearls, etc.) are not affected.
- **Persistence**: return points are written to `state.yml` in the plugin's
  data folder (`plugins/ModSpec/state.yml`) whenever state changes and on
  plugin disable, and reloaded on `onEnable`, so a stored return point
  survives a server restart. It's also saved on `PlayerQuitEvent` if the
  player logs out while still "in spec" (i.e. hasn't run `/norm` yet).

There is no `config.yml` — the plugin has no configurable settings beyond
permissions.

## Commands

| Command | Description | Permission |
|---|---|---|
| `/spec` | Enter spectator mode and store a return point | `modspec.spec` |
| `/norm` | Return to the stored location and go back to survival | `modspec.norm` |

## Permissions

| Permission | Description | Default |
|---|---|---|
| `modspec.spec` | Allows use of `/spec` | `op` |
| `modspec.norm` | Allows use of `/norm` | `op` |
| `modspec.use` | Grants both `/spec` and `/norm` (parent of the two above) | `op` |
| `modspec.bypass` | Bypasses the spec-mode teleport restriction (intended for admins) | `op` |

## Building

Requires JDK 21 and Maven. Uses the PaperMC repository for the `paper-api`
dependency (Paper 1.21.11-R0.1-SNAPSHOT, targeting `api-version: "26.1.2"`).

```
mvn package
```

The built jar will be in `target/`.

## Installing

Drop the built jar into your server's `plugins/` folder and restart (or
`/reload`) the server. No further configuration is required — grant
`modspec.use` (and `modspec.bypass` to trusted admins) via your permissions
plugin.
