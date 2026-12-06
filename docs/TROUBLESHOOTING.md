# Troubleshooting

## The GitHub build fails

| Message | Fix |
| --- | --- |
| `error: cannot find symbol` / `method X in class Y cannot be applied` | A Minecraft 1.21.11 mapping differs from the code. Copy the error lines (file and line number) and ask for a fix. |
| `Could not find or load main class org.gradle.wrapper.GradleWrapperMain` | `gradle/wrapper/gradle-wrapper.jar` was not uploaded. Add it to the repository. |
| `Permission denied: ./gradlew` | The workflow already runs `chmod +x ./gradlew`. If you run locally on Linux/macOS: `chmod +x gradlew`. |
| `Could not resolve ... fabric-loom` or `Plugin ... not found` | Check `loom_version` in `gradle.properties` and that `settings.gradle` still lists the Fabric Maven repository. |
| `Could not resolve net.fabricmc.fabric-api:fabric-api:...` | The `fabric_api_version` is wrong. Look up the current value at https://fabricmc.net/develop. |
| No workflow runs appear | The `.github/workflows` folder was not uploaded, or workflows are disabled in the Actions tab. |

## The mod does not load in game

- You need **Fabric Loader** (not Forge/NeoForge) and **Fabric API** for **Minecraft 1.21.11**.
- The mod JAR is the one **without** `-sources` in its name.
- Check `.minecraft/logs/latest.log` for lines containing `MON CLIENT` or `monclient`.

## Right Shift does nothing

- Keybinds only fire when no screen (chat, inventory) is open.
- Another mod may use the same key. Use `/mon` to open the menu, then rebind ClickGUI (middle-click it, press a key).
- On a title screen the menu works too, but HUD widgets only show in a world.

## HUD widgets are missing

- Enable them in the ClickGUI (HUD panel). Nothing is enabled until you turn it on the first time.
- F1 hides the HUD.
- A widget dragged off screen is pulled back; use `/mon hud` to reposition.

## Settings did not save

- Settings save about two seconds after a change and when the game closes cleanly. Avoid killing the process.
- Look in `.minecraft/config/monclient/`. If `profiles/<name>.json.corrupt-*` exists, the file was damaged and
  defaults were used; the latest copies are in `backups/`.

## Restoring a backup

Close the game, copy a file from `config/monclient/backups/` to `config/monclient/profiles/<name>.json`
(remove the timestamp from the name), and start the game.

## Reporting a bug

Include: the Minecraft version, Fabric Loader and Fabric API versions, the MON CLIENT version, and
`logs/latest.log` (or the crash report from `crash-reports/`).
