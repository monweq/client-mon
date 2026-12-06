package dev.monclient.client.keybind;

import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/** Converts GLFW key codes to and from readable names. */
public final class KeyNames {
    private static final Map<Integer, String> SPECIAL = new HashMap<>();

    static {
        SPECIAL.put(GLFW.GLFW_KEY_SPACE, "SPACE");
        SPECIAL.put(GLFW.GLFW_KEY_ESCAPE, "ESCAPE");
        SPECIAL.put(GLFW.GLFW_KEY_ENTER, "ENTER");
        SPECIAL.put(GLFW.GLFW_KEY_TAB, "TAB");
        SPECIAL.put(GLFW.GLFW_KEY_BACKSPACE, "BACKSPACE");
        SPECIAL.put(GLFW.GLFW_KEY_INSERT, "INSERT");
        SPECIAL.put(GLFW.GLFW_KEY_DELETE, "DELETE");
        SPECIAL.put(GLFW.GLFW_KEY_RIGHT, "RIGHT");
        SPECIAL.put(GLFW.GLFW_KEY_LEFT, "LEFT");
        SPECIAL.put(GLFW.GLFW_KEY_DOWN, "DOWN");
        SPECIAL.put(GLFW.GLFW_KEY_UP, "UP");
        SPECIAL.put(GLFW.GLFW_KEY_PAGE_UP, "PAGEUP");
        SPECIAL.put(GLFW.GLFW_KEY_PAGE_DOWN, "PAGEDOWN");
        SPECIAL.put(GLFW.GLFW_KEY_HOME, "HOME");
        SPECIAL.put(GLFW.GLFW_KEY_END, "END");
        SPECIAL.put(GLFW.GLFW_KEY_CAPS_LOCK, "CAPSLOCK");
        SPECIAL.put(GLFW.GLFW_KEY_LEFT_SHIFT, "LSHIFT");
        SPECIAL.put(GLFW.GLFW_KEY_RIGHT_SHIFT, "RSHIFT");
        SPECIAL.put(GLFW.GLFW_KEY_LEFT_CONTROL, "LCTRL");
        SPECIAL.put(GLFW.GLFW_KEY_RIGHT_CONTROL, "RCTRL");
        SPECIAL.put(GLFW.GLFW_KEY_LEFT_ALT, "LALT");
        SPECIAL.put(GLFW.GLFW_KEY_RIGHT_ALT, "RALT");
        SPECIAL.put(GLFW.GLFW_KEY_GRAVE_ACCENT, "GRAVE");
    }

    private KeyNames() {}

    public static boolean isValid(int key) {
        return key >= 0 && key <= GLFW.GLFW_KEY_LAST;
    }

    public static String name(int key) {
        if (key < 0) return "NONE";
        String special = SPECIAL.get(key);
        if (special != null) return special;
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) return "KP" + (key - GLFW.GLFW_KEY_KP_0);
        try {
            String n = GLFW.glfwGetKeyName(key, 0);
            if (n != null && !n.isEmpty()) return n.toUpperCase();
        } catch (Throwable ignored) {
            // GLFW not ready (e.g. very early startup)
        }
        return "KEY" + key;
    }

    /** @return the key code, {@code -1} for "none", or {@code -2} when the name is unknown. */
    public static int parse(String text) {
        if (text == null) return -2;
        String t = text.trim();
        if (t.equalsIgnoreCase("none") || t.equalsIgnoreCase("unbind")) return -1;
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            if (name(k).equalsIgnoreCase(t)) return k;
        }
        return -2;
    }
}
