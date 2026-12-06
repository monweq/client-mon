# Module reference

Every module below is implemented and uses only data the client already has. Settings appear in the ClickGUI
(right-click a module). All modules can be bound, favorited and hidden from the ArrayList.

## Client

| Module | Description |
| --- | --- |
| ClickGUI | Opens the menu (Right Shift). Owns the appearance settings: Theme, Color Mode (static, rainbow, gradient), Custom Accent / Accent 2 / Background, Opacity, Animation Speed, Corner Radius, Shadow, Tooltips. |
| Notifications | HUD widget showing short messages (module toggled, module disabled after errors). |

## Movement

| Module | Description |
| --- | --- |
| Toggle Sprint | Sprints automatically while the forward key is held (like vanilla's accessibility option). Setting: Sneak Cancels. |

## HUD (all draggable in the HUD editor; all have Color, Background and Shadow settings)

| Module | Description |
| --- | --- |
| Watermark | Customisable text, optional version, optional rainbow colour. |
| ArrayList | Lists enabled modules sorted by width, themed colours. |
| Coordinates | XYZ with configurable decimals, plus Overworld/Nether equivalent. |
| FPS | Frames per second. |
| Ping | Latency from the player list (shows "local" in singleplayer). |
| Clock | Real-world time, 12/24 hour, optional seconds. |
| Direction | Facing direction with yaw and pitch. |
| Biome | Biome at your position. |
| Speed | Movement speed in blocks per second. |
| Session Timer | Time since enabled / last world join. |
| Server Address | Address of the server (optional hide for streaming). |
| CPS | Left/right clicks per second (polled each frame; counts only with no screen open). |
| Keystrokes | WASD and jump key display. |
| Armor Durability | Durability of worn armor with a low-durability warning colour. |

## Known limitations

- TPS is not available to the client without server cooperation, so there is no TPS widget.
- CPS and Keystrokes reflect the game's input state; they are display-only and do not change input.
- Blur, custom fonts, UI scale, GUI layouts (Classic / Modern / Compact / Dashboard), a full colour picker
  (HSV / alpha sliders), GUI sounds and the keyboard-navigation mode are planned for Phase 2. Colours can already
  be typed as hex.

## Roadmap

| Phase | Scope | Status |
| --- | --- | --- |
| 1 | Project, module framework, settings, keybinds, persistence, basic ClickGUI, HUD basics | **Done** |
| 2 | Visual polish (blur, fonts, scale, layouts, colour picker), sound manager, more HUD widgets, config editor | Planned |
| 3 | Visual / render modules (sky, fog, particles, hand, zoom, freecam for local worlds, overlays, ...) | Planned |
| 4 | Exploration tools using only loaded, client-visible data (visited chunks, trails, waypoints, journals), with confidence notes | Planned |
| 5 | Practice, movement, building, macro and fun modules | Planned |
| 6 | Tests, optimisation, packaging, release automation | Partly (CI and release workflows exist) |

Features that cannot be done honestly (finding unloaded chunks, hidden players, server-side data) and anything that
works as an anti-cheat bypass are out of scope.

## Adding a module

1. Create a class extending `Module` (or `HudModule` for a HUD widget) under `module/categories/<category>/`.
2. Add settings with `add(new BoolSetting(...))` etc. in the class body; override `onTick`, `onEnable`, `onDisable`.
3. Register it in `ModuleManager.init()`.

Settings, keybinds, persistence, search, favorites and the GUI entry come for free.
