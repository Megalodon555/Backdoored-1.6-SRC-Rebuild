![ClickGUI](clickgui_backdoored1.6.jpg)

# Backdoored 1.6 (Rebuild)

A rebuilt, client-side **Minecraft 1.12.2 Forge** mod that reconstructs the *Backdoored 1.6* utility client.
It contains **96 modules** across 9 categories (GUI, HUD, combat helpers, render tweaks, QoL features),
implemented with Forge events plus a render-only coremod — no server-side changes, no packet exploits.

The full module-by-module audit against the original JAR lives in [`RECONSTRUCTION.md`](RECONSTRUCTION.md).

## Requirements

- **JDK 8** (the project targets Java 8)
- Minecraft **1.12.2** with **Forge 14.23.5.2864**

## Building

```bat
:: Windows
gradlew build

:: Linux / macOS
./gradlew build
```

The produced jar is `build/libs/backdoored-1.6-rebuilt.jar`.

To test in a dev environment:

```bat
.\gradlew.bat runClient
```

## Installation

1. Install Forge 14.23.5.2864 for Minecraft 1.12.2.
2. Drop `backdoored-1.6-rebuilt.jar` into the `mods` folder.
3. Launch the game. The mod is client-side only and works on any server (`acceptableRemoteVersions = "*"`).

## Usage

### Controls

| Action | Default |
| --- | --- |
| Open ClickGui | `;` key or `/bd menu` (also a *Backdoored* button on the main menu) |
| Open the alternate compact menu | `/bd compact` |
| Toggle a module | Its configured key bind |
| TabGui navigation | Arrow keys — Enter or Right opens a category / toggles a module |

In ClickGui: **right-click a category** to expand it, **right-click a module** to edit its options,
**drag a category header** to move the panel.

### Commands

All commands are available as `/bd <operation>` (alias of `/backdoored`), with the configurable chat
prefix (`.` by default; `-` also accepted). Legacy aliases such as `.t`, `.friends`, `.keybind`
and `.commands` are recognised too.

| Command | Description |
| --- | --- |
| `menu` / `compact` | Open ClickGui / compact menu |
| `toggle <module>` | Toggle a module |
| `set <module> <option> <value>` | Change a module option |
| `bind <module> <key>` / `unbind <module>` | Assign or clear a key bind |
| `drawn <module>` | Toggle module visibility in the GUI list |
| `friend add\|remove\|list ...` | Manage the friends list |
| `prefix [char]` | Show or set the chat prefix |
| `save` / `load` | Persist or reload configuration |
| `import <path>` | Import a friends list from a local file |
| `grabcoords` / `reloadsound` / `disconnect` | Copy coordinates, reload the sound system, disconnect |
| `viewinv <player>` | Show inventory data actually synchronised to the client |
| `fakeplayer` / `fakemsg` | Local dummy player / local fake chat message |
| `spectate <player>\|off` | Change the render view entity |
| `builder` / `nomadbase` | Building helpers using normal reachable interactions |
| `help` | List commands |

### Configuration files

Everything is stored in the `Backdoored` folder inside the game directory:

| File | Purpose |
| --- | --- |
| `config.json` | Module states, binds, options and the command prefix |
| `friends.txt` | Friends list |
| `chatbot.json` | Chat Bot rules, e.g. `{"hello": "Hi!"}` (reload by toggling the module) |
| `ChunkLogs.txt` | Chunk Logger output — dimension, chunk X/Z and chest count |

## Project structure

```
src/main/java/com/backdoored/client/
├── Backdoored.java          # @Mod entry point, key binds, main-menu button
├── Module.java              # Module enum (labels, categories, original startup order)
├── ClientSettings.java      # config.json / friends / prefix handling
├── BackdooredCommand.java   # /bd command + legacy chat prefixes
├── ClickGuiScreen.java      # ClickGui (panels, settings, dragging)
├── AlternateScreen.java     # Compact / Gui 2 alternate menu
├── OriginalHud.java         # HUD overlay (watermark, module list, rainbow)
├── *Modules.java            # Feature groups: Combat, Render, Movement, Player, ...
├── SwingConsole.java        # Optional desktop window on the Swing event thread
└── core/
    ├── VisualCore.java      # IFMLLoadingPlugin (coremod) entry
    └── VisualTransformer.java # Render-only ASM hooks (camera, chunks, enchants, skin)
src/main/resources/
├── mcmod.info               # Mod metadata
└── original-module-order.txt # Original 115-module startup order
```

## Scope and limitations

- **95 of the original 115 modules** are represented, plus the optional Compact Gui.
- Modules that relied on **packet exploits, server crashes, dupe glitches or keepalive manipulation**
  are intentionally **excluded** (e.g. PacketFly, Phase, God Mode, Server Crasher, Auto32k, Ping Spoof).
- The original Mixin hooks were replaced by Forge events and the render-only coremod; some behaviour
  is simplified and marked *Partial* in the audit.
- Not bundled: legacy login UI, capes, crash-report sender, native DLL, Discord RPC and hardware licensing.

See [`RECONSTRUCTION.md`](RECONSTRUCTION.md) for the complete status table of every module and hook.

## Credits

- Original authors: **keplerqq**, **cookiedragon234**, **Tigermouthbear**, **Carbolemons**
- Credits: Prelives, X0Z0, and keplerqq (source code reconstruction)
