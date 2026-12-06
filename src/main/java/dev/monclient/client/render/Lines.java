package dev.monclient.client.render;

import net.minecraft.client.gui.DrawContext;

/**
 * Draws straight 2D lines using only {@link DrawContext#fill}, merging pixel runs so a line costs roughly
 * {@code min(|dx|, |dy|) + 1} fills. A per-frame budget stops runaway drawing.
 */
public final class Lines {
    private static int budget;
    private static final double[] T = new double[2];

    private Lines() {}

    public static void beginFrame(int maxFills) {
        budget = maxFills;
    }

    public static int remaining() {
        return budget;
    }

    private static boolean clipTest(double p, double q) {
        if (p == 0) return q >= 0;
        double r = q / p;
        if (p < 0) {
            if (r > T[1]) return false;
            if (r > T[0]) T[0] = r;
        } else {
            if (r < T[0]) return false;
            if (r < T[1]) T[1] = r;
        }
        return true;
    }

    public static void draw(DrawContext ctx, double x1, double y1, double x2, double y2, int color, int th,
                            int w, int h) {
        if (budget <= 0) return;
        double dx = x2 - x1;
        double dy = y2 - y1;
        T[0] = 0;
        T[1] = 1;
        if (!clipTest(-dx, x1) || !clipTest(dx, w - x1) || !clipTest(-dy, y1) || !clipTest(dy, h - y1)) return;
        int ax = (int) Math.round(x1 + T[0] * dx);
        int ay = (int) Math.round(y1 + T[0] * dy);
        int bx = (int) Math.round(x1 + T[1] * dx);
        int by = (int) Math.round(y1 + T[1] * dy);
        int adx = Math.abs(bx - ax);
        int ady = Math.abs(by - ay);

        if (adx == 0 && ady == 0) {
            ctx.fill(ax, ay, ax + th, ay + th, color);
            budget--;
            return;
        }
        if (adx >= ady) {
            int sx = bx > ax ? 1 : -1;
            int startX = ax;
            int lastX = ax;
            int curY = ay;
            for (int i = 1; i <= adx; i++) {
                int x = ax + i * sx;
                int y = (int) Math.round(ay + (double) (by - ay) * i / adx);
                if (y != curY) {
                    hrun(ctx, startX, lastX, curY, th, color);
                    startX = x;
                    curY = y;
                }
                lastX = x;
            }
            hrun(ctx, startX, lastX, curY, th, color);
        } else {
            int sy = by > ay ? 1 : -1;
            int startY = ay;
            int lastY = ay;
            int curX = ax;
            for (int i = 1; i <= ady; i++) {
                int y = ay + i * sy;
                int x = (int) Math.round(ax + (double) (bx - ax) * i / ady);
                if (x != curX) {
                    vrun(ctx, curX, startY, lastY, th, color);
                    startY = y;
                    curX = x;
                }
                lastY = y;
            }
            vrun(ctx, curX, startY, lastY, th, color);
        }
    }

    private static void hrun(DrawContext ctx, int xa, int xb, int y, int th, int color) {
        ctx.fill(Math.min(xa, xb), y, Math.max(xa, xb) + th, y + th, color);
        budget--;
    }

    private static void vrun(DrawContext ctx, int x, int ya, int yb, int th, int color) {
        ctx.fill(x, Math.min(ya, yb), x + th, Math.max(ya, yb) + th, color);
        budget--;
    }
}
