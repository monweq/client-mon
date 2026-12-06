package dev.monclient.client.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.monclient.client.config.ConfigManager;
import dev.monclient.client.core.MonClient;
import dev.monclient.client.gui.BaseFinderScreen;
import dev.monclient.client.gui.ClickGuiScreen;
import dev.monclient.client.gui.HudEditorScreen;
import dev.monclient.client.keybind.KeyNames;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.ModuleManager;
import dev.monclient.client.scan.ScanService;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** The {@code /mon} client command. Client commands never leave your computer. */
public final class MonCommand {
    private static final SuggestionProvider<FabricClientCommandSource> MODULES = (ctx, builder) -> {
        List<String> ids = new ArrayList<>();
        for (Module m : ModuleManager.INSTANCE.all()) ids.add(m.getId());
        return CommandSource.suggestMatching(ids, builder);
    };

    private static final SuggestionProvider<FabricClientCommandSource> PROFILES = (ctx, builder) ->
            CommandSource.suggestMatching(ConfigManager.listProfiles(), builder);

    private MonCommand() {}

    private static LiteralArgumentBuilder<FabricClientCommandSource> lit(String name) {
        return ClientCommandManager.literal(name);
    }

    private static RequiredArgumentBuilder<FabricClientCommandSource, String> word(String name) {
        return ClientCommandManager.argument(name, StringArgumentType.word());
    }

    private static void say(FabricClientCommandSource src, String msg) {
        src.sendFeedback(Text.literal("[MON] " + msg));
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(lit("mon")
                .executes(ctx -> {
                    MonClient.openScreenNextTick(ClickGuiScreen::new);
                    return 1;
                })
                .then(lit("gui").executes(ctx -> {
                    MonClient.openScreenNextTick(ClickGuiScreen::new);
                    return 1;
                }))
                .then(lit("hud").executes(ctx -> {
                    MonClient.openScreenNextTick(HudEditorScreen::new);
                    return 1;
                }))
                .then(lit("bases")
                        .executes(ctx -> {
                            MonClient.openScreenNextTick(BaseFinderScreen::new);
                            return 1;
                        })
                        .then(lit("rescan").executes(ctx -> {
                            ScanService.INSTANCE.rescan();
                            return 1;
                        }))
                        .then(lit("clear").executes(ctx -> {
                            ScanService.INSTANCE.clear();
                            ScanService.INSTANCE.clearTarget();
                            return 1;
                        })))
                .then(lit("list").executes(ctx -> {
                    StringBuilder sb = new StringBuilder();
                    for (Module m : ModuleManager.INSTANCE.all()) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(m.getId()).append(m.isEnabled() ? "*" : "");
                    }
                    say(ctx.getSource(), "Modules (* = enabled): " + sb);
                    return 1;
                }))
                .then(lit("toggle").then(word("module").suggests(MODULES).executes(ctx -> {
                    Module m = ModuleManager.INSTANCE.byId(StringArgumentType.getString(ctx, "module"));
                    if (m == null || !m.isToggleable()) {
                        say(ctx.getSource(), "Unknown or non-toggleable module.");
                        return 0;
                    }
                    m.toggle();
                    return 1;
                })))
                .then(lit("bind").then(word("module").suggests(MODULES).then(word("key").executes(ctx -> {
                    Module m = ModuleManager.INSTANCE.byId(StringArgumentType.getString(ctx, "module"));
                    if (m == null) {
                        say(ctx.getSource(), "Unknown module.");
                        return 0;
                    }
                    int key = KeyNames.parse(StringArgumentType.getString(ctx, "key"));
                    if (key == -2) {
                        say(ctx.getSource(), "Unknown key. Use e.g. R, F6, RSHIFT, KP1 or NONE.");
                        return 0;
                    }
                    m.setKey(key);
                    say(ctx.getSource(), m.getName() + " bound to " + KeyNames.name(key));
                    return 1;
                }))))
                .then(lit("reset").executes(ctx -> {
                    ConfigManager.resetAll();
                    say(ctx.getSource(), "Everything reset to defaults (a backup was saved).");
                    return 1;
                }))
                .then(profileCommands())
                .then(lit("module")
                        .then(lit("export").then(word("module").suggests(MODULES).executes(ctx -> {
                            Module m = ModuleManager.INSTANCE.byId(StringArgumentType.getString(ctx, "module"));
                            if (m == null) {
                                say(ctx.getSource(), "Unknown module.");
                                return 0;
                            }
                            try {
                                say(ctx.getSource(), "Exported to " + ConfigManager.exportModule(m));
                                return 1;
                            } catch (IOException e) {
                                say(ctx.getSource(), "Export failed: " + e.getMessage());
                                return 0;
                            }
                        })))
                        .then(lit("import").then(word("module").suggests(MODULES).executes(ctx -> {
                            Module m = ModuleManager.INSTANCE.byId(StringArgumentType.getString(ctx, "module"));
                            if (m == null) {
                                say(ctx.getSource(), "Unknown module.");
                                return 0;
                            }
                            try {
                                ConfigManager.importModule(m);
                                say(ctx.getSource(), "Imported settings for " + m.getName());
                                return 1;
                            } catch (IOException e) {
                                say(ctx.getSource(), "Import failed: " + e.getMessage());
                                return 0;
                            }
                        })))));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> profileCommands() {
        return lit("profile")
                .then(lit("list").executes(ctx -> {
                    say(ctx.getSource(), "Active: " + ConfigManager.getActiveProfile()
                            + " | Available: " + String.join(", ", ConfigManager.listProfiles()));
                    return 1;
                }))
                .then(lit("save").then(word("name").executes(ctx -> {
                    String n = StringArgumentType.getString(ctx, "name");
                    if (!ConfigManager.saveProfileAs(n)) {
                        say(ctx.getSource(), "Invalid name (1-32 letters, digits, - or _).");
                        return 0;
                    }
                    say(ctx.getSource(), "Saved and switched to profile '" + n + "'.");
                    return 1;
                })))
                .then(lit("load").then(word("name").suggests(PROFILES).executes(ctx -> {
                    String n = StringArgumentType.getString(ctx, "name");
                    if (!ConfigManager.switchProfile(n)) {
                        say(ctx.getSource(), "Profile not found: " + n);
                        return 0;
                    }
                    say(ctx.getSource(), "Loaded profile '" + n + "'.");
                    return 1;
                })))
                .then(lit("delete").then(word("name").suggests(PROFILES).executes(ctx -> {
                    String n = StringArgumentType.getString(ctx, "name");
                    boolean ok = ConfigManager.deleteProfile(n);
                    say(ctx.getSource(), ok ? "Deleted '" + n + "'." : "Cannot delete (missing or currently active).");
                    return ok ? 1 : 0;
                })))
                .then(lit("export").then(word("name").suggests(PROFILES).executes(ctx -> {
                    try {
                        say(ctx.getSource(), "Exported to " + ConfigManager.exportProfile(StringArgumentType.getString(ctx, "name")));
                        return 1;
                    } catch (IOException e) {
                        say(ctx.getSource(), "Export failed: " + e.getMessage());
                        return 0;
                    }
                })))
                .then(lit("import").then(word("file").executes(ctx -> {
                    try {
                        String n = ConfigManager.importProfile(StringArgumentType.getString(ctx, "file"));
                        say(ctx.getSource(), "Imported and loaded profile '" + n + "'.");
                        return 1;
                    } catch (IOException e) {
                        say(ctx.getSource(), "Import failed: " + e.getMessage());
                        return 0;
                    }
                })));
    }
}
