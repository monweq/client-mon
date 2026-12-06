package dev.monclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class IntSetting extends Setting<Integer> {
    private final int min;
    private final int max;

    public IntSetting(String name, String description, int defaultValue, int min, int max) {
        super(name, description, Math.max(min, Math.min(max, defaultValue)));
        this.min = min;
        this.max = max;
    }

    public int getMin() { return min; }
    public int getMax() { return max; }
    public int val() { return value; }

    @Override
    protected Integer sanitize(Integer candidate) {
        return candidate == null ? null : Math.max(min, Math.min(max, candidate));
    }

    public float fraction() {
        return max == min ? 0f : (value - min) / (float) (max - min);
    }

    public void setFraction(float f) {
        f = Math.max(0f, Math.min(1f, f));
        set(Math.round(min + f * (max - min)));
    }

    @Override
    public JsonElement serialize() { return new JsonPrimitive(value); }

    @Override
    public void deserialize(JsonElement e) {
        try {
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) set(e.getAsInt());
        } catch (RuntimeException ignored) {
            // keep current value
        }
    }
}
