package dev.monclient.client.theme;

import dev.monclient.client.module.categories.client.ClickGuiModule;
import dev.monclient.client.util.ColorUtil;

/** Resolves the current GUI colours from the ClickGUI module settings. */
public final class Theme {
    public enum ColorMode { STATIC, RAINBOW, GRADIENT }

    public static final int TEXT = 0xFFF2F4F8;
    public static final int TEXT_DIM = 0xFF9AA1B0;

    private Theme() {}

    private static ThemePreset preset() {
        ClickGuiModule g = ClickGuiModule.INSTANCE;
        return g == null ? ThemePreset.MIDNIGHT : g.preset.get();
    }

    private static boolean custom() {
        return preset() == ThemePreset.CUSTOM;
    }

    /** Accent colour; {@code offset} (0-1) staggers rainbow/gradient animation between elements. */
    public static int accent(float offset) {
        ClickGuiModule g = ClickGuiModule.INSTANCE;
        ThemePreset p = preset();
        int a1 = custom() && g != null ? g.customAccent.argb() : p.accent;
        int a2 = custom() && g != null ? g.customAccent2.argb() : p.accent2;
        ColorMode mode = g == null ? ColorMode.STATIC : g.colorMode.get();
        return switch (mode) {
            case STATIC -> a1;
            case RAINBOW -> ColorUtil.rainbow(1f, offset);
            case GRADIENT -> {
                double t = (Math.sin(System.currentTimeMillis() / 1200.0 + offset * Math.PI * 2) + 1.0) / 2.0;
                yield ColorUtil.lerp(a1, a2, (float) t);
            }
        };
    }

    public static int accent() {
        return accent(0f);
    }

    public static int background() {
        ClickGuiModule g = ClickGuiModule.INSTANCE;
        int base = custom() && g != null ? g.customBackground.argb() : preset().background;
        int percent = g == null ? 90 : g.opacity.val();
        return ColorUtil.withAlpha(base, Math.round(255f * percent / 100f));
    }

    public static int header() {
        ClickGuiModule g = ClickGuiModule.INSTANCE;
        int base = custom() && g != null ? ColorUtil.lerp(g.customBackground.argb(), 0xFFFFFFFF, 0.06f) : preset().header;
        int percent = g == null ? 90 : g.opacity.val();
        return ColorUtil.withAlpha(base, Math.min(255, Math.round(255f * (percent + 5) / 100f)));
    }

    public static int cornerRadius() {
        ClickGuiModule g = ClickGuiModule.INSTANCE;
        return g == null ? 4 : g.cornerRadius.val();
    }

    public static float animSpeed() {
        ClickGuiModule g = ClickGuiModule.INSTANCE;
        return g == null ? 1f : g.animationSpeed.f();
    }

    public static boolean shadows() {
        ClickGuiModule g = ClickGuiModule.INSTANCE;
        return g == null || g.shadow.on();
    }

    public static boolean tooltips() {
        ClickGuiModule g = ClickGuiModule.INSTANCE;
        return g == null || g.tooltips.on();
    }
}
