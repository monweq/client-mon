package dev.monclient.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Brings profile JSON written by older versions up to {@link #CURRENT}.
 * Pure Gson, no Minecraft imports, so it is unit-testable.
 */
public final class ConfigMigrator {
    public static final int CURRENT = 1;

    private ConfigMigrator() {}

    public static int versionOf(JsonObject json) {
        try {
            JsonElement v = json.get("version");
            if (v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber()) return v.getAsInt();
        } catch (RuntimeException ignored) {
            // fall through
        }
        return 0;
    }

    /** Migrates in place and returns the same object. Files from a newer version are left untouched. */
    public static JsonObject migrate(JsonObject json) {
        int v = versionOf(json);
        if (v > CURRENT) return json;

        if (v < 1) {
            // v0 -> v1: introduce explicit "modules" and "panels" containers.
            ensureObject(json, "modules");
            ensureObject(json, "panels");
        }

        json.addProperty("version", CURRENT);
        return json;
    }

    private static void ensureObject(JsonObject parent, String key) {
        JsonElement e = parent.get(key);
        if (e == null || !e.isJsonObject()) parent.add(key, new JsonObject());
    }
}
