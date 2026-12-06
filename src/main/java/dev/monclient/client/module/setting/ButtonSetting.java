package dev.monclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.monclient.client.core.MonClient;

/** A clickable action shown in a module's settings. Has no persisted value. */
public final class ButtonSetting extends Setting<Boolean> {
    private final Runnable action;

    public ButtonSetting(String name, String description, Runnable action) {
        super(name, description, Boolean.FALSE);
        this.action = action;
    }

    public void run() {
        try {
            action.run();
        } catch (RuntimeException e) {
            MonClient.LOGGER.error("Button '{}' failed", getName(), e);
        }
    }

    @Override
    public JsonElement serialize() { return new JsonPrimitive(false); }

    @Override
    public void deserialize(JsonElement element) {
        // nothing to restore
    }

    @Override
    public String display() { return "Click"; }
}
