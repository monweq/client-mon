package dev.monclient.client.theme;

/** Built-in colour presets (RGB, opaque). {@link #CUSTOM} takes its colours from the ClickGUI settings. */
public enum ThemePreset {
    MIDNIGHT(0x0E1018, 0x161A26, 0x5B8CFF, 0x9B6BFF),
    NEON_PURPLE(0x120A1E, 0x1C1030, 0xB44CFF, 0xFF4CD2),
    CRIMSON(0x140A0C, 0x241014, 0xE0334C, 0xFF7A3C),
    OCEAN(0x08141C, 0x0E2230, 0x2BB8E8, 0x2B6BE8),
    EMERALD(0x08160F, 0x0F2619, 0x2ECC71, 0x1ABC9C),
    MINIMAL(0x181818, 0x222222, 0xE6E6E6, 0xA0A0A0),
    CUSTOM(0x101010, 0x1A1A1A, 0x5B8CFF, 0x9B6BFF);

    public final int background;
    public final int header;
    public final int accent;
    public final int accent2;

    ThemePreset(int background, int header, int accent, int accent2) {
        this.background = 0xFF000000 | background;
        this.header = 0xFF000000 | header;
        this.accent = 0xFF000000 | accent;
        this.accent2 = 0xFF000000 | accent2;
    }
}
