# AGENTS.md

## Mission

This repository is an open-source Minecraft events plugin. Work as a maintenance
agent: fix bugs, add contained features, and add new events without broad
rewrites.

Default to the smallest correct change. Do not refactor, rename, reorganize, or
modernize unrelated code unless the user explicitly asks for it.

## Baseline Rules

- Preserve the current Maven/Java architecture. This project targets Java 8 and
  legacy Bukkit/Spigot APIs.
- Do not add new dependencies, services, config systems, or build tools unless
  the task cannot be solved without them.
- Keep backwards compatibility for existing event config files and command
  behavior unless the user explicitly asks for a breaking change.
- Follow existing naming and style, including the current package layout,
  mutable manager pattern, Bukkit schedulers, and YAML config access.
- Preserve the MIT license header on Java files. New Java files should use the
  same header style as nearby files.
- Treat untracked or unrelated files as user work. Do not delete or revert them.
- Prefer evidence from code, logs, server behavior, and compile output over
  guesses.

## Project Map

- Main plugin bootstrap: `src/main/java/com/ars3ne/eventos/aEventos.java`
- Primary command: `src/main/java/com/ars3ne/eventos/commands/EventoCommand.java`
- Event API/base classes:
  - `src/main/java/com/ars3ne/eventos/api/Evento.java`
  - `src/main/java/com/ars3ne/eventos/api/EventoChat.java`
  - `src/main/java/com/ars3ne/eventos/api/EventoInterface.java`
  - `src/main/java/com/ars3ne/eventos/api/EventoType.java`
- Physical/arena events: `src/main/java/com/ars3ne/eventos/eventos/`
- Chat events: `src/main/java/com/ars3ne/eventos/eventos/chat/`
- Event listeners: `src/main/java/com/ars3ne/eventos/listeners/eventos/`
- Shared listeners:
  - `src/main/java/com/ars3ne/eventos/listeners/EventoListener.java`
  - `src/main/java/com/ars3ne/eventos/listeners/EventoChatListener.java`
- Managers: `src/main/java/com/ars3ne/eventos/manager/`
- Bukkit resources:
  - `src/main/resources/plugin.yml`
  - `src/main/resources/config.yml`
  - `src/main/resources/eventos/*.yml`
  - `src/main/resources/menus/*.yml`
- Bungee/Velocity-related code:
  - `src/main/java/com/ars3ne/eventos/bungeecord/aEventosBungeecord.java`
  - `src/main/java/com/ars3ne/eventos/hooks/BungeecordHook.java`
  - `src/main/java/com/ars3ne/eventos/endermod/SyncVelocity.java`
  - `src/main/resources/bungee.yml`

## Runtime Flow

- `aEventos.onEnable()` creates default config/resources, opens the storage
  connection, registers the setup listener, hooks optional plugins, starts
  autostart, enables the inventory API, registers plugin channels, and attaches
  `/evento`.
- `/evento iniciar <arquivo>` loads an event config via `EventoConfigFile`,
  reads `Evento.Type`, then dispatches either to `EventosManager` or
  `EventosChatManager`.
- `Evento.startCall()` and `EventoChat.startCall()` handle announcement calls
  and then invoke the event-specific `start()`.
- Event-specific classes are responsible for registering their own listeners in
  `start()` when needed and unregistering them in `stop()` with
  `HandlerList.unregisterAll(listener)`.
- Winners, participation, tags, cache, and GUI refresh are mostly handled in
  `Evento.setWinner`, `Evento.setWinners`, and `EventoChat.setWinner`.

## Adding Or Changing Events

Before adding a new enum/class, check whether the request is only a new config
variant of an existing type. Existing examples include `corrida.yml` using
`Type: "sign"` and `astronauta.yml` using `Type: "fall"`.

For a new physical event type, update these points together:

- `EventoType`: enum value, `getEventoType`, `getString`, and possibly
  `isEventoGuild`.
- `EventosManager`: constructor switch and `verify()` rules if the event needs
  required positions, empty inventory, Vault, clan hooks, or special validation.
- `src/main/java/com/ars3ne/eventos/eventos/<Event>.java`: extend `Evento` and
  override only the lifecycle methods needed for the behavior.
- `src/main/java/com/ars3ne/eventos/listeners/eventos/<Event>Listener.java`
  when gameplay needs Bukkit event hooks.
- `src/main/resources/eventos/<slug>.yml`: default config with the stable slug
  used by commands, autostart, menus, and stats.
- `aEventos.setupConfig()`: call `EventoConfigFile.create("<slug>")` so new
  installs receive the default config.
- `src/main/resources/menus/eventos.yml` when the event should appear in the
  GUI list.
- `README.md` only when the user-facing event list or setup docs need to change.

For a new chat event type, update these points together:

- `EventoType`: enum value, mapping methods, and `isEventoChat`.
- `EventosChatManager`: constructor switch and `verify()` if it requires Vault
  or another hook.
- `src/main/java/com/ars3ne/eventos/eventos/chat/<Event>.java`: extend
  `EventoChat`, usually overriding `parseMessage`, `parsePlayerMessage`,
  `winner`, `start`, and `stop`.
- Default YAML, `setupConfig()`, menu entry, and README as applicable.

## Bugfix Checklist

- Start from the actual execution path: command, manager, event class, listener,
  config key, and storage/cache side effects.
- Check both normal and Bungee/Velocity paths when touching join, leave, start,
  stop, winner commands, or broadcast/plugin-channel code.
- Keep Bukkit API calls on the main thread. `EventoChatListener` already moves
  async chat handling back to the scheduler before calling event logic.
- When touching inventory behavior, verify empty-inventory mode, save/restore
  mode, armor slots, spectators, disconnects, deaths, and manual `/evento sair`.
- When touching event shutdown, make sure listeners, scheduler state, players,
  spectators, world changes, temporary blocks, borders, clan friendly-fire, and
  manager state are cleaned up.
- When touching messages, preserve existing placeholders such as `@name`,
  `@winner`, `@players`, `@broadcasts`, `@money`, and event-specific tokens.
- When touching stats/tags, verify wins, participations, current winners,
  `TagManager`, `CacheManager`, and `InventoryManager.reload()` paths.

## Build And Verification

Useful commands from the repository root:

```powershell
mvn -q -DskipTests compile
mvn -q package
```

There is no test suite in the current tree. For code changes, use the narrowest
verification that gives confidence: compile first, then a short manual server
test plan for the touched command/event path.

Local caveat: `pom.xml` references system-scope jars under `libs/`:

- `libs/LegendChat.jar`
- `libs/Factions.jar`
- `libs/MassiveCore.jar`
- `libs/yClans-1.5.2-STABLE.jar`

The `libs/` directory is ignored by git and may be absent in a fresh checkout.
If Maven fails because these local jars are missing, report that directly and do
not change dependency strategy unless the task is specifically about build
cleanup.

## Scope Discipline

- For bug fixes, change only the files needed for the failing path.
- For features, keep configuration additions paired with code that reads them.
- For new events, keep behavior, listener, manager switch, default YAML, setup
  default, and GUI/docs changes synchronized.
- Do not silently remove support for optional hooks: LegendChat, SimpleClans,
  Vault, MassiveFactions, yClans, PlaceholderAPI, BungeeCord, or the existing
  Ender/Velocity sync path.
- If a requested change is risky for live servers, state the risk and propose
  the smallest safer alternative before implementing.
