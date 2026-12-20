# Changelog

All notable changes to Referee. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/);
versions follow [Semantic Versioning](https://semver.org/), so while Referee is 0.x a minor release can break things
(marked **Breaking** below).

## [0.4.0] - 2026-12-17

### Added
- `dev.tqqn.referee.database`: MongoDB support.
  - `MongoDriver` connects with `DatabaseCredentials` and pings the server, so a wrong host fails at startup.
  - `MongoObject<K>` and `@MongoItem("collection")` map objects to documents with Gson; `initialize()` runs after every read.
  - `read`/`readAsync` load an object, `upsertFields`/`upsertFieldsAsync` save it with a partial `$set` upsert.
  - `close()` waits up to 5 seconds for saves still running.
  - `DatabaseCredentials.from(section)` reads host, port, database, username and password from a config section.
- `ArenaConfigStore`: where map configs live.
  - `FileArenaConfigStore` reads and writes `<mapsDir>/<map>/arena.yml`.
  - `MongoArenaConfigStore` keeps one document per map in the `maps` collection.
  - `orElse(fallback)` reads from the fallback for maps the first store doesn't have yet, for migrating maps one at a time.
- `TemplateArena(plugin, template, worldName, configs)` and `TemplateArena.random(plugin, mapsDir, configs)` load the map's config from a store.
- `Arena.getData()`: the map's whole config, for a game's own keys.
- `ArenaConfig.data()`: the config the points were parsed from.

### Changed
- `TemplateArena` reads its config through the store, keyed by the template folder's name. Without a store it reads the template's own `arena.yml`, as before.
- `ArenaConfig.parse` accepts any `ConfigurationSection`.

### Breaking
- `Arena` has a new method, `getData()`. Classes that extend `AbstractArena` get it for free; other `Arena` implementations must add it.
- `ArenaConfig` has a third component, `data`. The 2-argument constructor still works, but record patterns must list all three components.

### Notes
- Referee doesn't ship the MongoDB driver. Games that use it list `org.mongodb:mongodb-driver-sync:5.16.0` under `libraries` in `plugin.yml`, and Paper downloads it.

## [0.3.3] - 2026-12-01
### Admin commands, spectator polish and a Paper 26.3 arena fix

Every match now comes with built-in admin commands to move through its states, spectators get a compass that
follows the player they're watching, and arenas work again across restarts on Paper 26.3.

### Added
- **Admin commands:** `/referee` (alias `/ref`, permission `referee.admin`) for staff:
  - `info`: the current state, its timer and how many players are playing or spectating
  - `nextstate` / `skip`: skip to the next state
  - `previousstate` / `back`: go back to the previous state
  - `freeze`: pause or resume the current state's timer, including the lobby countdown
  - `quickstart`: start the lobby countdown at 10 seconds, if there are enough players
  - `forcestart`: the same, even without enough players

  On by default; override `Match#adminCommands()` to return `false` to turn them off.
- **`Match#peekNextState()`, `previousState()` and `toggleFreeze()`**, for your own commands or tools.
- **Following compass:** after teleporting to a player through the menu, a spectator's compass points at that player
  and follows them. `SpectatorHandler#teleport(spectator, target)` does the same from your own code.
- **Open chat after the game:** `SpectatorHandler#setOpenChatOnEnd(true)` lets spectators use the normal chat again
  once the match is `ENDING`. Off by default.

### Fixed
- **Arenas on Paper 26.3:** Paper 26.3 stores worlds created through the API as a dimension of the main world
  (`worlds/<main>/dimensions/minecraft/<name>`). Referee only cleaned up the old location, so:
  - `TemplateArena` failed to load on the next start ("Refusing to overwrite existing migrated file").
  - `GeneratedArena` quietly reused the previous match's world instead of generating a fresh one.

  Both locations are now cleared before loading and on unload.

### Notes
- If your game had its own skip, freeze or force-start commands, you can drop them in favour of `/referee`.
- With `setOpenChatOnEnd(true)`, your game's own chat listener handles spectators again once the match is ending, so
  make sure it doesn't cancel their messages then.
- Already stuck with a leftover arena? Stop the server, delete `worlds/<main>/dimensions/minecraft/<arena>/` once and
  start again; from 0.3.3 on Referee cleans it up itself.

### Upgrading from 0.3.2
```xml
<dependency>
  <groupId>com.github.Tqqn</groupId>
  <artifactId>Referee</artifactId>
  <version>0.3.3</version>
</dependency>
```

**Full changelog:** https://github.com/Tqqn/Referee/compare/0.3.2...0.3.3

## [0.3.2] - 2026-11-15

### Added
- `SpectatorHandler#setTransparent(true)`: spectators see each other as see-through ghosts. Off by default.
- Spectators show as `✖ | name` in gray in tab and above their head; change it with
  `MatchMessages#spectatorNamePrefix()` and `spectatorNameColor()`.
- Spectator chat: spectators only chat with each other, with their team in front if they had one
  (`MatchMessages#spectatorChat(...)` and `spectatorChatTeam(...)`).
- Spectators are listed below the players in tab.

### Fixed
- Spectators could move items in their inventory.

## [0.3.1] - 2026-11-14

### Fixed
- Spectators could pick up arrows and tridents from the ground.
- Projectiles stopped at hidden spectators instead of flying through them.

## [0.3.0] - 2026-11-14

### Added
- Opt-in spectators: return `new SpectatorHandler<>(this)` from `Match#createSpectatorHandler()`. They fly in
  adventure mode, hidden from players, and can't touch the game.
- Spectator compass with a teleport menu of players still in the match (pages past 45 players). Unlike vanilla
  spectator mode, it can't teleport to eliminated players.
- Customisable teleport menu entries: extend `SpectatorHandler<P>` and override `headName`, `headLore` or
  `createHead`. By default an entry shows the player's team.
- Staff with `referee.spectate` can join a running match to spectate; override `PlayingState#canSpectate(player)`
  to change who may.
- `MatchMessages#teleportCompassName()`, `teleportMenuTitle()`, `teleportHeadTeam(...)` and `teleportHeadClick()`.

### Changed
- **Breaking:** `PlayingState#allowSpectators()` is replaced by `canSpectate(Player)`. Outsiders are refused on
  join (when permissions are known) instead of at login.
- Games that use spectators need the [Satchel](https://github.com/Tqqn/Satchel) plugin (`depend: [Satchel]`);
  `SpectatorHandler` refuses to start without it. Games without spectators don't need it.

## [0.2.0] - 2026-11-11

### Added
- `match.eliminate(player)` / `eliminate(uuid)`: makes the player a spectator and fires `PlayerEliminatedEvent`.
  When one player or team is left, `onDecided()` runs (default: the next state, usually `EndState`).
- `match.spectate(player)`: sets up a spectator (vanilla spectator mode); override for your own.
- `PlayingState`: the state where the game is played. Players who quit are eliminated, or get `rejoinSeconds()` to
  reconnect. Players who log in during the game spectate unless `allowSpectators()` is false. Sets the status to
  `IN_GAME`.
- `MatchMessages#playerDisconnected(...)`, `playerRejoined(...)` and `playerLeftMatch(...)`.

### Fixed
- README: the install snippet used `v0.1.0` (tags have no `v`) and `main-SNAPSHOT` (the branch is `master`).
- README: examples used the removed 3-argument `MatchSettings` and `envInt`, and missed `getLogger()`.

## [0.1.2] - 2026-11-06

### Added
- Logs when a state is entered and exited.

### Changed
- **Breaking:** `Match` has an abstract `getLogger()` every match must implement (usually `getPlugin().getLogger()`).

## [0.1.1] - 2026-11-05

### Added
- `AbstractState#getMatch()`.
- `WaitingState#getLeft()`: seconds left on the lobby countdown, -1 while waiting for players.

## [0.1.0] - 2026-11-05

First release.

### Added
- States with an optional countdown; listeners, commands and tasks registered in a state are cleaned up when it ends.
- `WaitingState`: lobby with a minimum-player countdown, cancel on leave, force start, team assignment.
- `EndState`: countdown, sends players to the lobby server, shuts the server down.
- `SoloMatch` and `TeamMatch` (one-player teams too), with swappable team assignment and eight team colours.
- Arenas: `TemplateArena` copies a prepared map, `GeneratedArena` creates a fresh world; named spawn points from
  `arena.yml`.
- `MatchSettings.fromEnv(...)` for container-per-match setups.
- Hooks for messages, team assignment and status publishing.

[0.3.0]: https://github.com/Tqqn/Referee/compare/0.2.0...0.3.0
[0.2.0]: https://github.com/Tqqn/Referee/compare/0.1.2...0.2.0
[0.1.2]: https://github.com/Tqqn/Referee/compare/0.1.1...0.1.2
[0.1.1]: https://github.com/Tqqn/Referee/compare/0.1.0...0.1.1
[0.1.0]: https://github.com/Tqqn/Referee/releases/tag/0.1.0
