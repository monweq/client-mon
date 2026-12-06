package dev.monclient.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.monclient.client.core.MonClient;
import dev.monclient.client.module.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Base class for every feature. A module has a lifecycle (enable / disable / tick), a keybind,
 * typed settings and persists itself to the active profile.
 */
public abstract class Module {
    private static Consumer<Module> toggleListener = m -> {};

    public static void setToggleListener(Consumer<Module> listener) {
        toggleListener = listener == null ? m -> {} : listener;
    }

    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();

    private boolean enabled;
    private int key = -1;
    private int defaultKey = -1;
    private boolean favorite;
    private boolean showInArrayList = true;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    // ---------------------------------------------------------------- identity

    public String getName() { return name; }

    /** Space-free identifier used in commands and as the JSON key. */
    public String getId() { return name.replace(" ", ""); }

    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public List<Setting<?>> getSettings() { return Collections.unmodifiableList(settings); }

    protected <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    // ---------------------------------------------------------------- state

    public boolean isEnabled() { return enabled; }

    /** Modules that are not toggleable (e.g. the ClickGUI entry) only react to their keybind. */
    public boolean isToggleable() { return true; }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean value) {
        if (value == enabled || !isToggleable()) return;
        applyEnabled(value);
        toggleListener.accept(this);
    }

    /** Applies the state and runs the lifecycle hook without notifying listeners. Errors disable the module. */
    public final void applyEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        try {
            if (value) onEnable();
            else onDisable();
        } catch (Throwable t) {
            MonClient.LOGGER.error("Module {} failed during {}", name, value ? "enable" : "disable", t);
            if (value) {
                enabled = false;
            }
        }
    }

    public int getKey() { return key; }
    public void setKey(int key) { this.key = key; changed(); }

    /** Sets the default keybind (called from subclass constructors). */
    protected void defaultKey(int key) {
        this.defaultKey = key;
        this.key = key;
    }

    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; changed(); }

    public boolean isShownInArrayList() { return showInArrayList; }
    public void setShownInArrayList(boolean show) { this.showInArrayList = show; changed(); }

    /** Extra text appended to the module name in the ArrayList, or {@code null}. */
    public String getArrayListInfo() { return null; }

    private void changed() {
        MonClient.markConfigDirty();
    }

    // ---------------------------------------------------------------- hooks

    protected void onEnable() {}
    protected void onDisable() {}

    /** Called every client tick while in a world and enabled. */
    public void onTick(MinecraftClient mc) {}

    /** Called when leaving a world / disconnecting. Reset cached state here. */
    public void onWorldLeave() {}

    /** Keybind pressed (no screen open). */
    public void onKeyPressed() { toggle(); }

    /** Clicked in the ClickGUI. */
    public void onGuiClick() { toggle(); }

    // ---------------------------------------------------------------- persistence

    public void resetToDefaults() {
        applyEnabled(false);
        key = defaultKey;
        favorite = false;
        showInArrayList = true;
        for (Setting<?> s : settings) s.reset();
        resetExtra();
    }

    protected void resetExtra() {}

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        if (isToggleable()) o.addProperty("enabled", enabled);
        o.addProperty("key", key);
        o.addProperty("favorite", favorite);
        o.addProperty("showInArrayList", showInArrayList);
        JsonObject s = new JsonObject();
        for (Setting<?> setting : settings) s.add(setting.getName(), setting.serialize());
        o.add("settings", s);
        writeExtra(o);
        return o;
    }

    public void fromJson(JsonObject o) {
        try {
            if (o.has("key") && o.get("key").isJsonPrimitive()) key = o.get("key").getAsInt();
            if (o.has("favorite") && o.get("favorite").isJsonPrimitive()) favorite = o.get("favorite").getAsBoolean();
            if (o.has("showInArrayList") && o.get("showInArrayList").isJsonPrimitive()) {
                showInArrayList = o.get("showInArrayList").getAsBoolean();
            }
            JsonElement s = o.get("settings");
            if (s != null && s.isJsonObject()) {
                JsonObject so = s.getAsJsonObject();
                for (Setting<?> setting : settings) {
                    if (so.has(setting.getName())) setting.deserialize(so.get(setting.getName()));
                }
            }
            readExtra(o);
            if (isToggleable() && o.has("enabled") && o.get("enabled").isJsonPrimitive()) {
                applyEnabled(o.get("enabled").getAsBoolean());
            }
        } catch (RuntimeException e) {
            MonClient.LOGGER.warn("Ignoring invalid config for module {}: {}", name, e.getMessage());
        }
    }

    protected void writeExtra(JsonObject o) {}
    protected void readExtra(JsonObject o) {}
}
