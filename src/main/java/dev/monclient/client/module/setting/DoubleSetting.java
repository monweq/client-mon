package dev.monclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class DoubleSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;

    public DoubleSetting(String name, String description, double defaultValue, double min, double max, double step) {
        super(name, description, Math.max(min, Math.min(max, defaultValue)));
        this.min = min;
        this.max = max;
        this.step = step <= 0 ? 0.01 : step;
    }

    public double getMin() { return min; }
    public double getMax() { return max; }
    public double val() { return value; }
    public float f() { return value.floatValue(); }

    @Override
    protected Double sanitize(Double candidate) {
        if (candidate == null || candidate.isNaN() || candidate.isInfinite()) return null;
        double snapped = Math.round(candidate / step) * step;
        // strip floating point noise
        snapped = Math.round(snapped * 1_000_000d) / 1_000_000d;
        return Math.max(min, Math.min(max, snapped));
    }

    public float fraction() {
        return max == min ? 0f : (float) ((value - min) / (max - min));
    }

    public void setFraction(float f) {
        f = Math.max(0f, Math.min(1f, f));
        set(min + f * (max - min));
    }

    @Override
    public JsonElement serialize() { return new JsonPrimitive(value); }

    @Override
    public void deserialize(JsonElement e) {
        try {
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) set(e.getAsDouble());
        } catch (RuntimeException ignored) {
            // keep current value
        }
    }

    @Override
    public String display() {
        return step >= 1 ? String.format("%.0f", value) : String.format("%.2f", value);
    }
}
