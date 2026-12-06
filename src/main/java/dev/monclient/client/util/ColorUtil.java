package dev.monclient.client.util;

/** Small ARGB colour helpers. Pure Java (no Minecraft imports) so it is unit-testable. */
public final class ColorUtil {
    private ColorUtil() {}

    public static int argb(int a, int r, int g, int b) {
        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static int alpha(int color) { return (color >>> 24) & 0xFF; }
    public static int red(int color) { return (color >> 16) & 0xFF; }
    public static int green(int color) { return (color >> 8) & 0xFF; }
    public static int blue(int color) { return color & 0xFF; }

    /** Replaces the alpha channel of {@code color} with {@code alpha} (0-255). */
    public static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    /** Multiplies the existing alpha by {@code factor} (0-1). */
    public static int scaleAlpha(int color, float factor) {
        return withAlpha(color, Math.round(alpha(color) * Math.max(0f, Math.min(1f, factor))));
    }

    /** Linear interpolation of two ARGB colours. */
    public static int lerp(int from, int to, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return argb(
                Math.round(alpha(from) + (alpha(to) - alpha(from)) * t),
                Math.round(red(from) + (red(to) - red(from)) * t),
                Math.round(green(from) + (green(to) - green(from)) * t),
                Math.round(blue(from) + (blue(to) - blue(from)) * t));
    }

    /** HSV (all components 0-1) to opaque ARGB. */
    public static int hsv(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        float c = v * s;
        float hh = h * 6f;
        float x = c * (1f - Math.abs(hh % 2f - 1f));
        float m = v - c;
        float r, g, b;
        int sector = (int) hh;
        switch (sector) {
            case 0 -> { r = c; g = x; b = 0; }
            case 1 -> { r = x; g = c; b = 0; }
            case 2 -> { r = 0; g = c; b = x; }
            case 3 -> { r = 0; g = x; b = c; }
            case 4 -> { r = x; g = 0; b = c; }
            default -> { r = c; g = 0; b = x; }
        }
        return argb(255, Math.round((r + m) * 255f), Math.round((g + m) * 255f), Math.round((b + m) * 255f));
    }

    /** Animated rainbow colour. {@code speed} is cycles per 10 seconds, {@code offset} is 0-1. */
    public static int rainbow(float speed, float offset) {
        double cycle = (System.currentTimeMillis() % 100000L) / 10000.0 * speed;
        return hsv((float) (cycle + offset), 0.75f, 1f);
    }

    /** Formats as {@code #AARRGGBB}. */
    public static String toHex(int argb) {
        return String.format("#%08X", argb);
    }

    /**
     * Parses {@code #RRGGBB}, {@code RRGGBB}, {@code #AARRGGBB} or {@code AARRGGBB}.
     * Six-digit values are treated as fully opaque.
     *
     * @return the ARGB value, or {@code null} when the text is not valid hex
     */
    public static Integer parseHex(String text) {
        if (text == null) return null;
        String s = text.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() != 6 && s.length() != 8) return null;
        try {
            long v = Long.parseLong(s, 16);
            if (s.length() == 6) v |= 0xFF000000L;
            return (int) v;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
