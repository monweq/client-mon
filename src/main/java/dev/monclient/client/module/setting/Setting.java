package dev.monclient.client.module.setting;

import com.google.gson.JsonElement;

/**
 * Base class for a persisted module setting. Contains no Minecraft imports so it can be unit tested.
 */
public abstract class Setting<T> {
    private static Runnable changeListener = () -> {};

    /** Called by the config system; invoked whenever any setting value changes. */
    public static void setChangeListener(Runnable listener) {
        changeListener = listener == null ? () -> {} : listener;
    }

    private final String name;
    private final String description;
    private final T defaultValue;
    protected T value;

    protected Setting(String name, String description, T defaultValue) {
        this.name = name;
        this.description = description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public T get() { return value; }
    public T getDefault() { return defaultValue; }

    public void set(T newValue) {
        T sanitized = sanitize(newValue);
        if (sanitized == null || sanitized.equals(value)) return;
        value = sanitized;
        changeListener.run();
    }

    public void reset() {
        set(defaultValue);
    }

    /** Clamps / validates a value before it is stored. Return {@code null} to reject. */
    protected T sanitize(T candidate) {
        return candidate;
    }

    public abstract JsonElement serialize();

    /** Must never throw: invalid data is ignored and the current value kept. */
    public abstract void deserialize(JsonElement element);

    /** Human readable value for the GUI. */
    public String display() {
        return String.valueOf(value);
    }
}
