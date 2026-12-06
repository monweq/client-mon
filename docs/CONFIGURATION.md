# Configuration

All data lives in `.minecraft/config/monclient/`:

```
client.json              which profile is active
profiles/<name>.json     one file per profile
backups/                 automatic backups (newest 10 per profile)
exports/                 files written by export commands
imports/                 drop files here before running an import command
```

## Profiles

A profile stores every module (enabled state, keybind, favorite flag, ArrayList flag, all settings, HUD position)
and the ClickGUI panel positions. Settings are saved automatically about two seconds after the last change, and
again when the game closes.

| Command | What it does |
| --- | --- |
| `/mon profile list` | Show the active profile and all profiles |
| `/mon profile save <name>` | Save the current state as `<name>` and switch to it |
| `/mon profile load <name>` | Switch to another profile (the current one is saved first) |
| `/mon profile delete <name>` | Delete a profile (not the active one) |
| `/mon profile export <name>` | Copy the profile to `config/monclient/exports/<name>.json` |
| `/mon profile import <file>` | Import `config/monclient/imports/<file>.json` and load it |
| `/mon module export <Module>` | Export one module to `exports/module-<Module>.json` |
| `/mon module import <Module>` | Import `imports/module-<Module>.json` into that module |
| `/mon reset` | Reset everything to defaults (a backup is made first) |

Profile names: 1-32 characters, letters, digits, `-` and `_`.

## Other commands

| Command | What it does |
| --- | --- |
| `/mon` or `/mon gui` | Open the ClickGUI |
| `/mon hud` | Open the HUD editor |
| `/mon list` | List modules (`*` = enabled) |
| `/mon toggle <Module>` | Toggle a module |
| `/mon bind <Module> <Key>` | Bind a key (`R`, `F6`, `RSHIFT`, `KP1`, or `NONE`) |

Module names in commands have no spaces, for example `ToggleSprint` or `SessionTimer`.

## File format

```json
{
  "version": 1,
  "modules": {
    "Coordinates": {
      "enabled": true,
      "key": -1,
      "favorite": false,
      "showInArrayList": true,
      "settings": { "Decimals": 1, "Color": "#FFFFFFFF" },
      "hudX": 4,
      "hudY": 20
    }
  },
  "panels": { "HUD": { "x": 10, "y": 32, "collapsed": false } }
}
```

`key` is a GLFW key code (`-1` = unbound; Right Shift = `344`). Colours are `#AARRGGBB`.

## Safety behaviour

- Writes are atomic (temporary file, then rename), so a crash cannot leave a half-written profile.
- A profile that cannot be parsed is renamed to `<name>.json.corrupt-<time>` and defaults are used.
- Unknown or invalid values are ignored and the default is kept.
- Files written by a newer version are loaded but their format version is not downgraded.
- Older files are migrated by `ConfigMigrator` when loaded.
