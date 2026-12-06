package dev.monclient.client.keybind;

import dev.monclient.client.core.MonClient;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/**
 * Polls GLFW once per tick and fires {@link Module#onKeyPressed()} on a rising edge.
 * Keybinds only fire while no screen is open, so typing in chat never triggers modules.
 */
public final class KeybindManager {
    private static final boolean[] PREV = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private static final boolean[] NOW = new boolean[GLFW.GLFW_KEY_LAST + 1];

    private KeybindManager() {}

    public static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long handle = mc.getWindow().getHandle();
        boolean canFire = mc.currentScreen == null;

        java.util.List<Module> modules = ModuleManager.INSTANCE.all();

        // 1) sample the current state of every bound key
        for (int i = 0; i < modules.size(); i++) {
            int k = modules.get(i).getKey();
            if (KeyNames.isValid(k)) NOW[k] = GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
        }

        // 2) fire on rising edges
        if (canFire) {
            for (int i = 0; i < modules.size(); i++) {
                Module m = modules.get(i);
                int k = m.getKey();
                if (KeyNames.isValid(k) && NOW[k] && !PREV[k]) {
                    try {
                        m.onKeyPressed();
                    } catch (Throwable t) {
                        MonClient.LOGGER.error("Keybind action of {} failed", m.getName(), t);
                    }
                }
            }
        }

        // 3) remember state (also while a screen is open so held keys do not fire on close)
        for (int i = 0; i < modules.size(); i++) {
            int k = modules.get(i).getKey();
            if (KeyNames.isValid(k)) PREV[k] = NOW[k];
        }
    }
}
