package dev.monclient.client.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

class ConfigMigratorTest {
    @Test
    void versionlessFileIsUpgraded() {
        JsonObject json = new JsonObject();
        ConfigMigrator.migrate(json);
        assertEquals(ConfigMigrator.CURRENT, ConfigMigrator.versionOf(json));
        assertTrue(json.get("modules").isJsonObject());
        assertTrue(json.get("panels").isJsonObject());
    }

    @Test
    void existingModulesArePreserved() {
        JsonObject json = new JsonObject();
        JsonObject modules = new JsonObject();
        modules.addProperty("marker", true);
        json.add("modules", modules);
        ConfigMigrator.migrate(json);
        assertTrue(json.getAsJsonObject("modules").has("marker"));
    }

    @Test
    void newerFilesAreLeftUntouched() {
        JsonObject json = new JsonObject();
        json.addProperty("version", ConfigMigrator.CURRENT + 5);
        ConfigMigrator.migrate(json);
        assertEquals(ConfigMigrator.CURRENT + 5, ConfigMigrator.versionOf(json));
        assertFalse(json.has("modules"));
    }

    @Test
    void garbageVersionIsTreatedAsZero() {
        JsonObject json = new JsonObject();
        json.addProperty("version", "banana");
        assertEquals(0, ConfigMigrator.versionOf(json));
    }
}
