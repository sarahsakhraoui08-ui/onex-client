# ONEX CLIENT 1.0.0

Fabric client mod for Minecraft Java 1.21.11.

## Status

| Part | State |
|---|---|
| Core (modules, game mode profiles, statistics, config, HUD editor and ClickGUI logic) | Unit-tested separately; Minecraft integration build pending |
| Minecraft adapter (`src/main/java/dev/onex/client`: OnexClient, McCanvas, GameReader, GameEffects, two screens) | **Never compiled**. Written for Yarn 1.21.11+build.4 |
| JAR | **Not built yet** |
| In game | **Not tested** |

## Build

### Option A: GitHub (nothing to install)
1. Create a GitHub repository and upload the contents of this folder, including the `.github` folder.
2. Open the **Actions** tab and wait for "Build ONEX CLIENT".
3. Download the `onex-client-jar` artifact. Use `onex-client-1.0.0.jar`, not the `-sources` one.

If the build fails, copy the lines containing `error:` from the log.

### Option B: your computer
Requires JDK 21, Gradle 9.2.1 and internet access.

    gradle build

The JAR appears in `build/libs/`. `gradle runClient` starts a development game.

## Install
1. Install Fabric Loader 0.18.x for Minecraft 1.21.11 from https://fabricmc.net/use/
2. Put Fabric API (1.21.11) and `onex-client-1.0.0.jar` in the `.minecraft/mods` folder.
3. Start the Fabric profile.

## Controls
- **Right Shift**: open the ClickGUI (change it in Options > Controls).
- Click a card to open its settings; click the switch to enable it.
- Number settings: click `<` to decrease, elsewhere to increase. Other settings: left/right click cycles.
- Module keybind: open the module, click Keybind, press a key (Esc or Delete clears it).
- HUD Editor: drag to move, mouse wheel or corner to resize, right click to hide.

Configuration is stored in `.minecraft/config/onexclient/`.

## Limits
- Combat modules show information only. No automation, aim assistance or packet changes.
- Item ESP and the Exploits diagnostics work only in singleplayer (not on servers, including a LAN world you join).
- Hits are estimated from the target's health dropping within 0.6 s of your attack; other damage sources can be counted.
- Fullbright uses client-side night vision.
- Particle Customization switches the vanilla particle amount (All, Decreased, Minimal). No per-particle control.
- Nametag customization is an extra tag above visible players; the vanilla nametag is unchanged.
- World overlays ignore temporary FOV changes (sprinting, speed effects), so they can drift slightly.
- French covers main navigation and common buttons only.
- Check a server's rules before using any client mod there.

## Test the core without Minecraft

    GSON=/path/to/gson.jar ./test-core.sh

## Layout
`client` (Fabric/Minecraft code, module system), `combat`, `gamemodes`, `movement`, `player`, `render`, `world`,
`exploits`, `misc`, `gui`, `hud`, `settings`, `config`, `events`, `utilities`.
