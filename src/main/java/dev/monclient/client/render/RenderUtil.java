package dev.monclient.client.render;

import net.minecraft.client.gui.DrawContext;

/** 2D drawing helpers built only on {@link DrawContext#fill} so they work on any 1.21.x renderer. */
public final class RenderUtil {
    private RenderUtil() {}

    /** Filled rounded rectangle. Corner rows are drawn as inset scanlines (cheap: 2*r fills). */
    public static void fillRounded(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.min(radius, Math.min(w, h) / 2);
        if (r <= 0) {
            ctx.fill(x, y, x + w, y + h, color);
            return;
        }
        ctx.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * (double) r - dy * dy));
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    /** Soft drop shadow built from a few expanding translucent rounded rectangles. */
    public static void shadow(DrawContext ctx, int x, int y, int w, int h, int radius, int layers) {
        for (int i = layers; i >= 1; i--) {
            int alpha = Math.max(2, 26 / (i + 1));
            fillRounded(ctx, x - i, y - i + 1, w + i * 2, h + i * 2, radius + i, alpha << 24);
        }
    }

    public static void outline(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static boolean inside(double px, double py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }
}
