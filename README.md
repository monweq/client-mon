# MON CLIENT

An original, open-source utility and customization client for **Minecraft Java 1.21.11** on the **Fabric** loader.
It is built around a clean module framework, an animated ClickGUI, a drag-and-drop HUD and JSON profiles.

> **Fair play:** MON CLIENT is intended for singleplayer, local testing and servers that explicitly allow client
> mods. It does not contain anti-cheat bypasses, packet exploits, hidden-player detection or server-information
> extraction, and it never will. Always follow the rules of the server you play on.

## Status

This repository is being built in phases. **Phase 1 is implemented** (framework, settings, keybinds, persistence,
ClickGUI, HUD, commands, CI). Later phases (visuals, exploration, practice, utilities, fun) are on the roadmap in
[docs/MODULES.md](docs/MODULES.md) and are **not** present yet; nothing is stubbed to look finished.

Implemented now:

- Module framework: enable/disable lifecycle, keybinds, boolean / integer / double / enum / colour / text settings,
  tooltips, favorites, "show in ArrayList" flag, safe error handling (a module that keeps throwing is disabled).
- Animated ClickGUI (**Right Shift**): draggable and collapsible category panels, instant search, expandable
  settings, eased animations, rounded panels, shadows, preset themes (Midnight, Neon Purple, Crimson, Ocean, Emerald,
  Minimal, Custom), static / rainbow / gradient accent, opacity, animation speed and corner-radius settings.
- HUD editor with drag-and-drop widgets.
- 17 working modules (see the module reference).
- JSON profiles with auto-save, backups, reset, import/export and versioned migration.
- `/mon` client command.
- GitHub Actions build and release workflows.

## Install (players)

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for **Minecraft 1.21.11**.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11 and put it in your `mods` folder.
3. Put `mon-client-<version>.jar` into the same `mods` folder.
4. Launch the game and press **Right Shift** to open the menu.

Where to get the JAR: see [docs/BUILD_ON_GITHUB.md](docs/BUILD_ON_GITHUB.md) (build it on GitHub, no local setup needed).

## Controls

| Action | How |
| --- | --- |
| Open / close menu | Right Shift (rebindable), or `/mon` |
| Toggle module | Left-click it |
| Show module settings | Right-click it |
| Bind a key | Middle-click the module, or Right-click → "Bind" row, then press a key (Backspace clears) |
| Reset a setting | Right-click the setting (sliders, toggles, colours, text) |
| Edit colour / text | Click it, type, press Enter (colours: `#RRGGBB` or `#AARRGGBB`) |
| Search | Just start typing while the menu is open |
| Move HUD widgets | `HUD Editor` button in the menu, or `/mon hud` |

## Build locally

Requirements: JDK 21.

```bash
./gradlew build          # Windows: gradlew.bat build
./gradlew runClient      # start a dev client
```

The mod JAR is written to `build/libs/`.

## Documentation

- [Build it on GitHub (step by step)](docs/BUILD_ON_GITHUB.md)
- [Configuration](docs/CONFIGURATION.md)
- [Module reference and roadmap](docs/MODULES.md)
- [Troubleshooting](docs/TROUBLESHOOTING.md)

## Project layout

```
src/main/java/dev/monclient/client/
  core/       entrypoint (MonClient)
  module/     Module, ModuleManager, Category, setting/ (typed settings), categories/ (concrete modules)
  config/     ConfigManager (profiles, backups), ConfigMigrator
  keybind/    KeybindManager, KeyNames
  command/    /mon command
  gui/        ClickGuiScreen, HudEditorScreen
  hud/        HudModule base class, HudRenderer, NotificationManager
  render/     RenderUtil (rounded rectangles, shadows)
  theme/      Theme, ThemePreset
  util/       ColorUtil, Easing
```

Packages from the original architecture list that are not used yet (`event`, `sound`, `waypoint`, `macro`,
`profile`) will be added with the phases that need them.

## License

MIT, see [LICENSE](LICENSE). Replace the copyright holder with your name. MON CLIENT contains no code or assets
from other clients. If you add third-party code or assets, keep their licenses and credit them here. Any
bundled audio or fonts must be your own or properly licensed.
