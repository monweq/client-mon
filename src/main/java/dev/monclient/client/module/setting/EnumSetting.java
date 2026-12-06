package dev.monclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class EnumSetting<E extends Enum<E>> extends Setting<E> {
    private final E[] constants;

    public EnumSetting(String name, String description, E defaultValue) {
        super(name, description, defaultValue);
        this.constants = defaultValue.getDeclaringClass().getEnumConstants();
    }

    public E[] getConstants() { return constants; }

    public void cycle(boolean forward) {
        int idx = value.ordinal() + (forward ? 1 : -1);
        idx = (idx % constants.length + constants.length) % constants.length;
        set(constants[idx]);
    }

    @Override
    public JsonElement serialize() { return new JsonPrimitive(value.name()); }

    @Override
    public void deserialize(JsonElement e) {
        if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) return;
        String s = e.getAsString();
        for (E c : constants) {
            if (c.name().equalsIgnoreCase(s)) {
                set(c);
                return;
            }
        }
    }

    @Override
    public String display() {
        String n = value.name().toLowerCase().replace('_', ' ');
        StringBuilder sb = new StringBuilder(n.length());
        boolean up = true;
        for (char ch : n.toCharArray()) {
            sb.append(up ? Character.toUpperCase(ch) : ch);
            up = ch == ' ';
        }
        return sb.toString();
    }
}
