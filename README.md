# OpenVoxel ModLoader — server

[English](#english) · [Español](#español)

Part of [github.com/OpenVoxel-ModLoader](https://github.com/OpenVoxel-ModLoader):
[ModLoader-Client](https://github.com/OpenVoxel-ModLoader/ModLoader-Client) · **ModLoader-Server** (this repo) ·
[docs](https://github.com/OpenVoxel-ModLoader/openvoxel-modloader.github.io) · [ModLoader-ModsExamples](https://github.com/OpenVoxel-ModLoader/ModLoader-ModsExamples) · [ModLoader-Server-Example](https://github.com/OpenVoxel-ModLoader/ModLoader-Server-Example)

## English

**1.3.0 — target game build `0.0.9-Debug`.**

The 0.0.8-Debug game jar no longer ships a dedicated server main class (`ServerMain` was removed;
the server is the integrated `net.openvoxel.server.GameServer`). This repo now provides one:
`ModLoader-v1.3.0-vgame-0.0.9-Debug-server.jar` is both the **headless dedicated server
bootstrap** (`ServerBoot`) and the **ModLoader core plugin**. The game jar is used unmodified, on
the classpath. A server must run the exact same game build as its clients (the handshake kicks a
different build).

Code layout (`src/main/java/com/happyuky7/openvoxelmoding/server/`): `boot` (dedicated server),
`api` (helper API for plugins), `core`, `config`, `permissions`, `net` (ModLoader client channel),
`command`, `item` (native ModLoader items), `listener`, `tablist`, `player`, `world`.

### Run a dedicated server

1. Put the game jar (`openvoxel-0.0.9-Debug.jar`, the same file the launcher uses) at
   `server/openvoxel.jar`, or set `server.game-jar` in `server.properties.yml`, or the
   `OPENVOXEL_GAME_JAR` environment variable. Inside the launcher folder it is found automatically
   (`Game/versions/0.0.9-Debug/`).
2. `start.bat` / `start.ps1` (Windows) or `./start.sh` (Linux/macOS). Java 11+ (the launcher's
   `Game/runtime/jre-11` is used when present). The core jar is built on first start if missing.
3. Or directly: `java -jar ModLoader-v1.3.0-vgame-0.0.9-Debug-server.jar [options]`
   (it relaunches itself with the game jar on the classpath), or
   `java -cp openvoxel.jar:ModLoader-...-server.jar com.happyuky7.openvoxelmoding.server.boot.ServerBoot`.

Options (override `server.properties.yml`, section `server`): `--port N`, `--world DIR`,
`--seed N|random`, `--online-mode true|false`, `--auth-server URL`, `--server-id ID`,
`--save-interval MIN`, `--game-jar PATH`, `--config FILE`, `--version`, `--help`.

The console reads commands from stdin (`help`, `say`, `players`, `kick`, `save`, `stop`...).
`stop`, Ctrl+C or SIGTERM disable plugins and save the world. The world folder uses the same
format as singleplayer saves (`world.properties`), so a singleplayer world can be copied in.
Plugins: `plugins/*.jar` (`mods/*.jar` are copied there on start). The boot writes
`plugins/ModLoader-core.jar` (just a `plugin.yml`) so plugins can `depend`/`softdepend` on `ModLoader`.

### Native items

All ModLoader items (tools, swords, armor, food, materials, crafting table, chest, bed) are
registered as **native game materials** with their textures, so every client gets them through
the game's own item registry — vanilla clients too. `/give [player] <item> [count]` replaces the
native one, adds permissions (`openvoxel.command.give`, `.give.others`) and accepts
`minecraft:`/`modloader:` prefixes and `block:<name>`. Server-side behaviour: eating food
(right-click a block, or `/mluse` from the ModLoader client for right-click in the air), sword
melee on swing (the game has no native melee), tool/sword durability stored in NBT
(`modloader:damage`). Disable with `gameplay.modloader-items: false`.

### Crafting, chests, beds and singleplayer

- Crafting runs on the server against the native inventory: the ModLoader client gets the recipe list
  (`ML:recipes`) and crafts with `/mlcraft <recipe> [times]`; 3x3 recipes need a crafting table within 6 blocks.
- Chests are native container block entities: right-click (`/mlinteract x y z` from the client) opens the
  game's container screen, the contents are saved in the world and dropped when the chest is broken.
  Crafting tables answer `ML:openui crafting3 x y z`; beds set the respawn point (`plugins/ModLoader/beds.properties`).
- Singleplayer: the ModLoader client runs this jar inside the integrated server (`boot.Integrated.prepare`).
  There is no console or autosave there, the files live in that server's plugins folder, and the local
  player is an operator while the world allows cheats (`<world>/modloader/world.properties`, `cheats`).

### Plugin API (`com.happyuky7.openvoxelmoding.server.api`)

Add `depend: [ModLoader]` to your `plugin.yml` (or `softdepend` plus a `getPlugin("ModLoader") != null`
check, with the ModLoader calls in a separate class) and compile against this jar.

```java
// Commands with permission, usage, aliases and tab completion (ModLoader clients complete them)
ModLoader.command(this, "arena").description("Arena control").usage("<start|stop> [player]")
    .permission("myplugin.arena").minArgs(1)
    .arg(0, Completions.of("start", "stop")).arg(1, Completions.players())
    .executor((player, args) -> { /* ... */ }).register();

// Native items, declared once: work in singleplayer and on dedicated servers
ModItems.of(this).item("ruby").texture("textures/ruby.png").maxStack(64).tags("gem").register();
ModItems.of(this).item("ruby_apple").texture("textures/ruby_apple.png").food(6).register();

// Crafting recipes (crafting runs on the server: key C and the crafting table on ModLoader clients)
CraftingRecipes.shaped("ruby_apple", 1, new String[]{"RRR", "RAR", "RRR"}, 'R', "ruby", 'A', "apple");

// Scheduler helpers
Tasks.countdown(this, 10, s -> server.broadcast("Starting in " + s), this::start);
Task t = Tasks.everySeconds(this, 1, this::tick); t.cancel();

// Titles, action bar, sidebar (ModLoader clients; vanilla clients get a chat fallback for titles)
ModLoader.sendTitle(player, "&6Round 1", "&7Fight!");
ModLoader.setSidebar(player, "&eArena", "Alive: 5", "Kills: 2");

// Config, MOTD, permissions, placeholders, world save
YamlConfig cfg = Configs.load(this, "config.yml");
ModLoader.setMotd("&aEvent today!");
if (Permissions.has(player, "myplugin.vip")) { /* ... */ }
ModLoader.registerPlaceholder("arena", p -> arenaName(p));
```

Events: `ModdedClientJoinEvent` (a player joined with the ModLoader client), `PlayerMeleeEvent`
(cancellable weapon hit: grace periods, safe zones). Javadoc of the whole server (plugin API first):
<https://openvoxel-modloader.github.io/javadoc/server/index.html>, or build it with `javadoc.bat` /
`./javadoc.sh` (`dist/javadoc`) or `./gradlew javadocJar`.

### Build

`./gradlew jar` or `build.bat` / `build.sh`. Needs the game jar (`OPENVOXEL_GAME_JAR`, or
`server/openvoxel.jar`, or the launcher folder).

## Español

**1.3.0 — versión del juego `0.0.9-Debug`.**

El jar del juego 0.0.8-Debug ya no trae servidor dedicado (`ServerMain` se eliminó; el servidor es
el integrado `net.openvoxel.server.GameServer`). Este repo lo aporta:
`ModLoader-v1.3.0-vgame-0.0.9-Debug-server.jar` es a la vez el **arranque de servidor
dedicado sin ventana** (`ServerBoot`) y el **plugin núcleo del ModLoader**. El jar del juego se
usa sin modificar, en el classpath. El servidor debe usar la misma build que los clientes (el
handshake expulsa otra build).

### Ejecutar un servidor dedicado

1. Pon el jar del juego (`openvoxel-0.0.9-Debug.jar`, el mismo que usa el launcher) en
   `server/openvoxel.jar`, o indica `server.game-jar` en `server.properties.yml`, o la variable
   `OPENVOXEL_GAME_JAR`. Dentro de la carpeta del launcher se encuentra solo
   (`Game/versions/0.0.9-Debug/`).
2. `start.bat` / `start.ps1` (Windows) o `./start.sh` (Linux/macOS). Java 11+ (se usa
   `Game/runtime/jre-11` del launcher si existe). El jar del núcleo se compila si falta.
3. O directamente: `java -jar ModLoader-v1.3.0-vgame-0.0.9-Debug-server.jar [opciones]`.

Opciones (sobrescriben la sección `server` de `server.properties.yml`): `--port N`,
`--world CARPETA`, `--seed N|random`, `--online-mode true|false`, `--auth-server URL`,
`--server-id ID`, `--save-interval MIN`, `--game-jar RUTA`, `--config FICHERO`, `--version`, `--help`.

La consola lee comandos de stdin (`help`, `say`, `players`, `kick`, `save`, `stop`...). `stop`,
Ctrl+C o SIGTERM desactivan los plugins y guardan el mundo. La carpeta del mundo tiene el mismo
formato que los mundos de un jugador (`world.properties`). Plugins: `plugins/*.jar` (los
`mods/*.jar` se copian ahí). El arranque escribe `plugins/ModLoader-core.jar` (solo un
`plugin.yml`) para que los plugins puedan usar `depend`/`softdepend: [ModLoader]`.

### Ítems nativos

Todos los ítems del ModLoader (herramientas, espadas, armaduras, comida, materiales, mesa de
crafteo, cofre, cama) se registran como **materiales nativos** con sus texturas: todos los
clientes los reciben por el registro de ítems del juego, también los clientes sin ModLoader.
`/give [jugador] <ítem> [cantidad]` sustituye al nativo con permisos (`openvoxel.command.give`,
`.give.others`). Comportamiento en servidor: comer (clic derecho en un bloque o `/mluse` desde el
cliente ModLoader), golpe con espada al hacer swing (el juego no tiene combate cuerpo a cuerpo
nativo), durabilidad en NBT (`modloader:damage`). Se desactiva con `gameplay.modloader-items: false`.

### Crafteo, cofres, camas y un jugador

El crafteo se hace en el servidor sobre el inventario nativo (`/mlcraft`, lista `ML:recipes`; las recetas 3x3
necesitan una mesa a 6 bloques). Los cofres son contenedores nativos guardados con el mundo (se abren con
`/mlinteract` desde el cliente y sueltan su contenido al romperse); la mesa abre la rejilla 3x3 del cliente y
la cama fija el punto de reaparición. En un jugador el núcleo corre dentro del servidor integrado, sin consola,
con sus ficheros en esa carpeta de plugins, y el jugador local es operador si el mundo permite trucos.

### API para plugins (`com.happyuky7.openvoxelmoding.server.api`)

Añade `depend: [ModLoader]` (o `softdepend` comprobando `getPlugin("ModLoader") != null`) a tu `plugin.yml` y compila contra este jar. `ModLoader.command`
(comandos con permiso, uso, alias y autocompletado), `ModItems` (ítems nativos declarados una
vez), `CraftingRecipes` (recetas de crafteo, que se hace en el servidor), `Tasks`/`Task` (temporizadores y cuentas atrás), `Configs`, `ModLoader.sendTitle` /
`sendActionBar` / `setSidebar`, `setMotd`, `Permissions.has`, `registerPlaceholder`, `saveWorld`
y los eventos `ModdedClientJoinEvent` y `PlayerMeleeEvent` (golpe cancelable). Ver el ejemplo de arriba,
[ModLoader-Server-Example](https://github.com/OpenVoxel-ModLoader/ModLoader-Server-Example) y el
[Javadoc completo](https://openvoxel-modloader.github.io/javadoc/server/index.html) (`javadoc.bat` / `./javadoc.sh`).

### Compilar

`./gradlew jar` o `build.bat` / `build.sh`. Necesita el jar del juego (`OPENVOXEL_GAME_JAR`,
`server/openvoxel.jar` o la carpeta del launcher).
