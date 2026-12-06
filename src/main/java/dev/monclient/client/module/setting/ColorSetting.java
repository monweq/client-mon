package dev.monclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.monclient.client.util.ColorUtil;

/** An ARGB colour. Persisted as {@code #AARRGGBB}. */
public final class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, String description, int argb) {
        super(name, description, argb);
    }

    public int argb() { return value; }

    @Override
    public JsonElement serialize() { return new JsonPrimitive(ColorUtil.toHex(value)); }

    @Override
    public void deserialize(JsonElement e) {
        if (e == null || !e.isJsonPrimitive()) return;
        Integer parsed = ColorUtil.parseHex(e.getAsString());
        if (parsed != null) set(parsed);
    }

    @Override
    public String display() { return ColorUtil.toHex(value); }
}
