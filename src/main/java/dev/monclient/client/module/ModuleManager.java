package dev.monclient.client.module;

import dev.monclient.client.core.MonClient;
import dev.monclient.client.module.categories.client.ClickGuiModule;
import dev.monclient.client.module.categories.client.NotificationsModule;
import dev.monclient.client.module.categories.exploration.BaseFinderModule;
import dev.monclient.client.module.categories.exploration.ChunkScannerModule;
import dev.monclient.client.module.categories.hud.ArmorDurabilityModule;
import dev.monclient.client.module.categories.hud.ArrayListModule;
import dev.monclient.client.module.categories.hud.BiomeModule;
import dev.monclient.client.module.categories.hud.ClockModule;
import dev.monclient.client.module.categories.hud.CoordinatesModule;
import dev.monclient.client.module.categories.hud.CpsModule;
import dev.monclient.client.module.categories.hud.DirectionModule;
import dev.monclient.client.module.categories.hud.FpsModule;
import dev.monclient.client.module.categories.hud.KeystrokesModule;
import dev.monclient.client.module.categories.hud.PingModule;
import dev.monclient.client.module.categories.hud.ServerAddressModule;
import dev.monclient.client.module.categories.hud.SessionTimerModule;
import dev.monclient.client.module.categories.hud.SpeedModule;
import dev.monclient.client.module.categories.hud.WatermarkModule;
import dev.monclient.client.module.categories.movement.ToggleSprintModule;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Registry of all modules plus the safe per-tick dispatcher. */
public final class ModuleManager {
    public static final ModuleManager INSTANCE = new ModuleManager();

    private final List<Module> modules = new ArrayList<>();
    private final Map<String, Module> byId = new HashMap<>();
    private final Map<Module, Integer> errorCounts = new HashMap<>();
    private boolean initialised;

    private ModuleManager() {}

    /** Registers every built-in module. Safe to call more than once. */
    public void init() {
        if (initialised) return;
        initialised = true;

        // Client
        register(new ClickGuiModule());
        register(new NotificationsModule());

        // Exploration
        register(new BaseFinderModule());
        register(new ChunkScannerModule());

        // Movement
        register(new ToggleSprintModule());

        // HUD
        register(new WatermarkModule());
        register(new ArrayListModule());
        register(new CoordinatesModule());
        register(new FpsModule());
        register(new PingModule());
        register(new ClockModule());
        register(new DirectionModule());
        register(new BiomeModule());
        register(new SpeedModule());
        register(new SessionTimerModule());
        register(new ServerAddressModule());
        register(new CpsModule());
        register(new KeystrokesModule());
        register(new ArmorDurabilityModule());
    }

    public void register(Module module) {
        String id = module.getId().toLowerCase(Locale.ROOT);
        if (byId.containsKey(id)) {
            throw new IllegalStateException("Duplicate module id: " + module.getId());
        }
        modules.add(module);
        byId.put(id, module);
    }

    public List<Module> all() {
        return Collections.unmodifiableList(modules);
    }

    public Module byId(String id) {
        return id == null ? null : byId.get(id.toLowerCase(Locale.ROOT));
    }

    public List<Module> inCategory(Category category) {
        List<Module> out = new ArrayList<>();
        for (Module m : modules) if (m.getCategory() == category) out.add(m);
        return out;
    }

    public List<Module> favorites() {
        List<Module> out = new ArrayList<>();
        for (Module m : modules) if (m.isFavorite()) out.add(m);
        return out;
    }

    /** Ticks every enabled module. A module that throws is disabled after repeated failures. */
    public void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        for (int i = 0; i < modules.size(); i++) {
            Module m = modules.get(i);
            if (!m.isEnabled()) continue;
            try {
                m.onTick(mc);
            } catch (Throwable t) {
                int n = errorCounts.merge(m, 1, Integer::sum);
                MonClient.LOGGER.error("Module {} threw during tick ({}/3)", m.getName(), n, t);
                if (n >= 3) {
                    errorCounts.remove(m);
                    m.setEnabled(false);
                    MonClient.notify(m.getName() + " disabled after repeated errors (see log)");
                }
            }
        }
    }

    public void onWorldLeave() {
        for (Module m : modules) {
            try {
                m.onWorldLeave();
            } catch (Throwable t) {
                MonClient.LOGGER.error("Module {} failed in onWorldLeave", m.getName(), t);
            }
        }
    }
}
