# aEventos Event Manager Migration Design

## Context

The legacy source is `EnderPlugin/modules/eventmanager`, not the standalone
`EventSystem` project. That module existed because the real event plugin at the
time was external and closed source. The target now is to move the useful
management behavior into `aEventos`, where the event lifecycle is already local
and configurable.

The migration is intentionally limited to the event server. Proxy-side shortcuts
from regular servers remain outside this scope. The existing EnderPlugin will
remain available at runtime and is now a required dependency because global
broadcasts must use the new EnderPlugin Global Broadcast API.

## Goals

- Keep `aEventos` as the source of truth for starting, stopping, joining,
  spectating, configuring, and storing event results.
- Move the useful server-side event management behavior from
  `EnderPlugin/modules/eventmanager` into `aEventos`.
- Keep schedules and menu data in configuration, not in a hardcoded event enum.
- Use `br.com.endercraft.enderplugin.api.broadcast.GlobalBroadcast` for network
  announcements.
- Preserve existing aEventos command behavior unless a managed path explicitly
  extends it.
- Keep implementation changes small and aligned with the existing manager,
  command, YAML, and Bukkit scheduler patterns.

## Non-Goals

- Do not port the closed-source yPlugins API or keep compatibility with yPlugins
  commands.
- Do not migrate proxy transfer commands for non-event servers into aEventos.
- Do not introduce Redis or database code directly in aEventos; EnderPlugin owns
  the Global Broadcast API and its Redis integration.
- Do not replace the existing aEventos event implementations.
- Do not move schedule definitions back into Java source.

## Source Behavior To Preserve

The legacy EnderPlugin module provides these behaviors:

- Tracks the current managed event and the last managed event.
- Starts events on configured times.
- Sends repeated event announcements with reward text, player count, and calls
  remaining.
- Offers admin commands for start, stop, forcestart, sendback, and announceWin.
- Opens an `/eventos` list menu.
- Exposes placeholders for whether an event is happening, its label, remaining
  calls, and upcoming events.
- Runs visual state commands for DecentHolograms, such as enabling the current
  event hologram and disabling the no-event hologram.
- Sends global messages to configured server groups.

Only the parts that make sense on the event server move into aEventos.

## Target Architecture

Add a small management layer inside aEventos instead of copying the old module
literally.

The existing aEventos managers stay authoritative:

- `EventosManager` owns physical events.
- `EventosChatManager` owns chat events.
- `Evento` and `EventoChat` own call/start/stop/winner behavior.
- `EventoCommand` remains the main command entry point.
- `AutoStart.Times`, `eventos/*.yml`, and `menus/*.yml` remain the primary
  configuration surfaces.

The new management layer coordinates these existing parts and exposes the legacy
server-side conveniences.

## Components

### EventController

Create `com.ars3ne.eventos.manager.EventController`.

Responsibilities:

- Load and parse `AutoStart.Times`.
- Keep derived schedule entries in memory for upcoming-event placeholders.
- Track the current managed event identifier, display label, and last managed
  event.
- Track the current announcement count when the managed path starts an event.
- Start physical or chat events through existing aEventos managers.
- Stop and force-start through the existing event instances.
- Publish global announcements through a broadcast wrapper.
- Execute configured visual state commands.
- Expose read-only state for placeholders and command handlers.
- Cancel any own scheduler tasks in `shutdown()`.

The controller must not duplicate the full `Evento.startCall()` lifecycle. It
should call the existing aEventos start path and let event classes continue to
handle player admission, minimum players, teleporting, real start, winners, and
cleanup.

### Schedule Entry

Use either a small `EventScheduleEntry` class or a private static class inside
`EventController`.

Fields:

- event identifier, matching the config filename without `.yml`
- optional day constraint
- hour and minute
- next occurrence timestamp

This replaces the old hardcoded `Event` enum schedule.

### Global Broadcast Publisher

Create a narrow wrapper, for example
`com.ars3ne.eventos.manager.GlobalBroadcastPublisher`.

Responsibilities:

- Call `GlobalBroadcast.servers(...).messages(...).actionbar(...).title(...).subtitle(...).send()`.
- Log a warning if the returned `CompletableFuture<Boolean>` completes with
  `false` or an exception.
- Avoid adding any Redis, Jedis, or EnderCore internals to aEventos.

EnderPlugin is a required dependency, so this wrapper can directly import
`br.com.endercraft.enderplugin.api.broadcast.GlobalBroadcast`.

### Commands

Keep `EventoCommand` as the command executor.

Managed command behavior:

- `/evento iniciar <evento>` should route through `EventController.startManagedEvent`
  when EventManager is enabled, then fall back to existing behavior only when
  the manager is disabled.
- `/evento parar` and `/evento cancelar` should route through
  `EventController.stopManagedEvent(true)` when enabled.
- `/evento forcestart` should still call the current event's force start path,
  but the controller should update its state and send the configured global
  admin-start broadcast.
- `/evento announceWin <nick> <evento>` should publish a global win
  announcement only. It must not register a real aEventos victory.
- `/eventos` should open the existing event list GUI. This can be implemented
  as an alias or a dedicated command mapped to the same executor.
- Existing `/sair` command behavior stays unchanged.

The old `sendback` command is out of scope because this migration covers only
the event server.

### PlaceholderAPI

Extend `PlaceholderAPIHook` with the managed event placeholders:

- `%aeventos_event_happening%`
- `%aeventos_event_label%`
- `%aeventos_event_announces%`
- `%aeventos_event_comming_1%`
- `%aeventos_event_comming_2%`
- `%aeventos_event_coming_1%`
- `%aeventos_event_coming_2%`

`comming` is kept for compatibility with the legacy typo. `coming` is an alias
for new usage.

Placeholder values:

- `event_happening`: `true` or `false`
- `event_label`: configured display name of the current event, or `Nenhum`
- `event_announces`: calls remaining when known, or `0`
- `event_comming_N` / `event_coming_N`: formatted next event line using the
  configured event label and time distance

Existing stats and tag placeholders remain unchanged.

### Config

Add a compact `EventManager` section to `config.yml`:

```yaml
EventManager:
  Enabled: true
  Default rewards: "&a$&f50.000 &b+ &6Token de Evento"
  GlobalBroadcast:
    Servers:
      - "all"
    Messages:
      Announce:
        - ""
        - " <#d919ff>* @name"
        - " &#d919ff* &7Para participar, use &#d919ff/evento"
        - " &#d919ff* &7Premios: @reward"
        - " &#d919ff* &7Jogadores participando: &f@players"
        - " &#d919ff* &7Chamadas restantes: &f@broadcasts"
        - ""
      Cancelled:
        - ""
        - " <#d919ff>* @name"
        - " &#d919ff* &cEvento cancelado por um administrador."
        - ""
      ForceStart:
        - ""
        - " <#d919ff>* @name"
        - " &#d919ff* &aEvento iniciado por um administrador."
        - ""
      Win:
        - ""
        - " <#d919ff>* @name"
        - " &#d919ff* &7O jogador &f@winner&7 ganhou o evento!"
        - ""
    Actionbar:
      Announce: "&7Digite &#d919ff/evento &7para entrar."
      Cancelled: "&cEvento cancelado por um administrador."
      ForceStart: "&aEvento iniciado por um administrador."
      Win: "&#d919ff@winner &7ganhou o evento @name"
  Visual state commands:
    On start:
      - "dh on eventoagora"
      - "dh on iniciangoagora"
      - "dh off eventonenhum"
    On stop:
      - "dh off eventoagora"
      - "dh off iniciangoagora"
      - "dh on eventonenhum"
```

The implementation can keep command lists empty by default if the current server
does not always use DecentHolograms. The command names above represent the
legacy behavior and should be configurable, not hardcoded.

Server-specific reward overrides from the old EnderPlugin format can be carried
forward with a compatible optional syntax:

```yaml
EventManager:
  GlobalBroadcast:
    Servers:
      - "survival"
      - "rankup|&a$&f75.000 &b+ &6Token de Evento"
```

Entries without `|` use `EventManager.Default rewards`. Entries with `|` send a
separate announcement to the server/group before the separator using the reward
after it.

### Menu Config

Keep the existing `menus/eventos.yml` event list as the source of menu labels,
icons, and lore.

The initial migration does not change the menu format. Menu lore can use
PlaceholderAPI placeholders if the server already parses them in inventory text.

### plugin.yml

Add EnderPlugin as a required dependency:

```yaml
depend: [EnderPlugin]
softdepend: [LegendChat, SimpleClans, Vault, MassiveFactions, yClans, PlaceholderAPI]
```

Add `/eventos` as a command or alias if the current Bukkit command registration
requires it.

### pom.xml

Add a compile-time dependency on EnderPlugin using the local Maven setup that is
already used by the EnderPlugin workspace.

The dependency should be provided at runtime by the server:

```xml
<dependency>
  <groupId>br.com.endercraft</groupId>
  <artifactId>EnderPlugin</artifactId>
  <version>1.0-SNAPSHOT</version>
  <scope>provided</scope>
</dependency>
```

If Maven cannot resolve this from the current aEventos repo, add a local
repository path that points to a checked-in or generated local Maven repository.
Do not shade EnderPlugin into aEventos.

## Data Flow

### Startup

1. `aEventos.onEnable()` runs the existing setup.
2. After configs and hooks are ready, it creates `EventController` when
   `EventManager.Enabled` is true.
3. `EventController` parses `AutoStart.Times`, validates event config names, and
   prepares upcoming-event state.

### Scheduled Start

1. When EventManager is enabled, the controller schedule loop reaches a
   configured time. When EventManager is disabled, the existing `AutoStarter`
   remains the schedule path.
2. Controller checks there is no physical or chat event running.
3. Controller resolves the event config file.
4. Controller starts the correct aEventos manager.
5. Controller updates `now`, `lastEvent`, visual commands, and global announce
   state.
6. Event lifecycle continues in `Evento.startCall()` or `EventoChat.startCall()`.

The final implementation should avoid two independent schedulers starting the
same event. The clean path is to let the controller own managed schedule state
when EventManager is enabled, and keep `AutoStarter` as the legacy path when it
is disabled.

### Manual Start

1. Admin runs `/evento iniciar <evento>`.
2. Command validates permissions and arguments as today.
3. Controller starts the event through the same manager path.
4. Controller sends the configured global announcement.

### Stop And Cancel

1. Admin runs `/evento parar` or `/evento cancelar`.
2. Controller stops the active physical or chat event through the existing stop
   methods.
3. Controller sends configured cancel broadcast when forced.
4. Controller runs visual stop commands.
5. Controller clears `now` and resets announcement state.

### Force Start

1. Admin runs `/evento forcestart`.
2. Existing event force-start behavior is invoked.
3. Controller publishes the configured force-start broadcast.
4. Controller updates managed state consistently.

### Win Announcement

1. Admin runs `/evento announceWin <nick> <evento>`.
2. Controller resolves the event display name from config/menu.
3. Controller publishes a GlobalBroadcast win announcement.
4. No database win, tag, cache, or aEventos winner state is changed.

## Error Handling

- Missing EnderPlugin: plugin load fails because EnderPlugin is a required
  dependency.
- Global broadcast `send()` returns false or fails: log a warning with event
  identifier and operation, but do not cancel gameplay.
- Invalid schedule entry: log once on config load or reload and ignore that
  entry.
- Missing event config on start: keep current `Messages.Invalid event`.
- Already running event: keep current `Messages.Already happening`.
- Missing visual command plugin: Bukkit command failure is allowed to surface in
  console; it should not stop the event.
- EventManager disabled: keep legacy aEventos behavior.

## Verification

Compile:

```powershell
mvn -q -DskipTests compile
```

Manual server checks:

- Start plugin with EnderPlugin available.
- Run `/eventos` and confirm the list GUI opens.
- Run `/evento iniciar parkour` and confirm event starts through aEventos.
- Join with `/evento`, force start, and stop.
- Configure an `AutoStart.Times` entry a few minutes ahead and confirm only one
  start occurs.
- Confirm global broadcasts appear through Velocity with EnderPlugin Redis
  enabled.
- Confirm visual commands run on start and stop when configured.
- Confirm `%aeventos_event_happening%`, `%aeventos_event_label%`,
  `%aeventos_event_announces%`, `%aeventos_event_comming_1%`, and
  `%aeventos_event_coming_1%`.
- Run `/evento announceWin Player parkour` and confirm global win announcement
  without adding a real victory.

## Risks

- The current tree already contains broad uncommitted changes. Implementation
  must avoid mixing this migration with unrelated edits.
- EnderPlugin dependency resolution may require local Maven installation or a
  local repository path.
- Existing `SyncVelocity` calls are spread across event lifecycle code. Replacing
  them should be done through a narrow wrapper so local event semantics do not
  change.
- If both old `AutoStarter` and new controller schedule loop run, events can
  double-start. The implementation must make one path authoritative.
