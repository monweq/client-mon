package dev.monclient.client.scan;

import dev.monclient.client.core.MonClient;
import dev.monclient.client.module.categories.exploration.BaseFinderModule;
import dev.monclient.client.module.categories.exploration.ChunkScannerModule;
import dev.monclient.client.render.Lines;
import dev.monclient.client.render.Projector;
import dev.monclient.client.render.RenderUtil;
import dev.monclient.client.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draws the in-world markers for scan results: floating label (title, X/Y/Z, confidence), a vertical beam,
 * and a bounding-box outline. Everything is projected to the screen, so it is visible through terrain
 * (underground bases included).
 */
public final class BaseOverlay {
    private static final Projector PROJ = new Projector();
    private static final double[] P = new double[2];
    private static final double[] SEG = new double[4];
    private static final double[] CAM = new double[3];
    private static final int[][] EDGES = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    private static final class Cache {
        List<? extends ScanMarker> source;
        final List<ScanMarker> sorted = new ArrayList<>();
        int stamp = -100;
    }

    private static final Cache BASES = new Cache();
    private static final Cache STRUCTURES = new Cache();
    private static int frame;
    private static int errors;

    private BaseOverlay() {}

    public static void render(DrawContext ctx, MinecraftClient mc) {
        BaseFinderModule bf = BaseFinderModule.INSTANCE;
        ChunkScannerModule cs = ChunkScannerModule.INSTANCE;
        boolean bfOn = bf != null && bf.isEnabled();
        boolean csOn = cs != null && cs.isEnabled();
        if (!bfOn && !csOn) return;
        try {
            if (!PROJ.setup(mc)) return;
            frame++;
            Lines.beginFrame(2500);
            TextRenderer tr = mc.textRenderer;
            ScanService svc = ScanService.INSTANCE;

            if (bfOn) {
                draw(ctx, tr, BASES, svc.bases(), bf.maxLabels.val(), bf.labelDistance.val(), bf.boxDistance.val(),
                        bf.showBox.on(), bf.showBeam.on(), bf.showLabel.on(), bf.color.argb() | 0xFF000000);
            }
            if (csOn) {
                draw(ctx, tr, STRUCTURES, svc.structures(), cs.maxLabels.val(), cs.labelDistance.val(), 0,
                        false, cs.showBeam.on(), cs.showLabel.on(), cs.color.argb() | 0xFF000000);
            }
            if (svc.hasTarget()) {
                int accent = bfOn ? bf.color.argb() | 0xFF000000 : cs.color.argb() | 0xFF000000;
                drawTarget(ctx, tr, svc, accent);
            }
            boolean progress = (bfOn && bf.showProgress.on()) || (csOn && cs.showProgress.on());
            if (progress && svc.isScanning()) drawProgress(ctx, tr, svc);
        } catch (Throwable t) {
            errors++;
            MonClient.LOGGER.error("Scan overlay failed ({}/3)", errors, t);
            if (errors >= 3) {
                errors = 0;
                if (bfOn) bf.setEnabled(false);
                if (csOn) cs.setEnabled(false);
                MonClient.notify("Scan markers disabled after repeated errors (see log)");
            }
        }
    }

    private static void refresh(Cache c, List<? extends ScanMarker> src, int maxLabels, int maxDist) {
        if (c.source == src && frame - c.stamp < 10) return;
        c.source = src;
        c.stamp = frame;
        c.sorted.clear();
        double ex = PROJ.eyeX();
        double ez = PROJ.eyeZ();
        double lim = maxDist <= 0 ? Double.MAX_VALUE : (double) maxDist * maxDist;
        for (ScanMarker m : src) {
            double dx = m.centerX() - ex;
            double dz = m.centerZ() - ez;
            if (dx * dx + dz * dz <= lim) c.sorted.add(m);
        }
        c.sorted.sort(Comparator.comparingDouble(m -> {
            double dx = m.centerX() - ex;
            double dz = m.centerZ() - ez;
            return dx * dx + dz * dz;
        }));
        while (c.sorted.size() > maxLabels) c.sorted.remove(c.sorted.size() - 1);
    }

    private static void draw(DrawContext ctx, TextRenderer tr, Cache cache, List<? extends ScanMarker> src,
                             int maxLabels, int maxDist, int boxDist, boolean box, boolean beam, boolean label,
                             int accent) {
        refresh(cache, src, maxLabels, maxDist);
        int w = PROJ.width();
        int h = PROJ.height();
        for (ScanMarker m : cache.sorted) {
            double cx = m.centerX();
            double cy = m.centerY();
            double cz = m.centerZ();
            double dx = cx - PROJ.eyeX();
            double dy = cy - PROJ.eyeY();
            double dz = cz - PROJ.eyeZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (box && dist <= boxDist) drawBox(ctx, m, ColorUtil.withAlpha(accent, 220), w, h);
            if (beam) {
                double y0 = m.minY();
                if (PROJ.projectSegment(cx, y0, cz, cx, y0 + 400, cz, SEG)) {
                    Lines.draw(ctx, SEG[0], SEG[1], SEG[2], SEG[3], ColorUtil.withAlpha(accent, 170), 2, w, h);
                }
            }
            if (label && PROJ.project(cx, m.maxY() + 2.5, cz, P)) {
                String t2 = "X " + (int) Math.floor(cx) + "  Y " + (int) Math.floor(cy) + "  Z " + (int) Math.floor(cz);
                String t3 = m.confidence() + "% confidence  |  " + (int) dist + "m";
                drawLabel(ctx, tr, P[0], P[1], m.title(), accent, t2, t3, m.confidence());
            }
        }
    }

    private static void drawBox(DrawContext ctx, ScanMarker m, int color, int w, int h) {
        double x0 = m.minX();
        double y0 = m.minY();
        double z0 = m.minZ();
        double x1 = m.maxX() + 1.0;
        double y1 = Math.max(m.maxY() + 1.0, y0 + 2.0);
        double z1 = m.maxZ() + 1.0;
        double[][] c = {
                {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1},
                {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        for (int[] e : EDGES) {
            double[] a = c[e[0]];
            double[] b = c[e[1]];
            if (PROJ.projectSegment(a[0], a[1], a[2], b[0], b[1], b[2], SEG)) {
                Lines.draw(ctx, SEG[0], SEG[1], SEG[2], SEG[3], color, 1, w, h);
            }
        }
    }

    public static int confidenceColor(int conf) {
        if (conf < 60) return ColorUtil.lerp(0xFFEF4444, 0xFFFACC15, Math.max(0f, (conf - 20) / 40f));
        return ColorUtil.lerp(0xFFFACC15, 0xFF22C55E, Math.min(1f, (conf - 60) / 40f));
    }

    private static void drawLabel(DrawContext ctx, TextRenderer tr, double sx, double sy, String t1, int accent,
                                  String t2, String t3, int conf) {
        int w = Math.max(tr.getWidth(t1), Math.max(tr.getWidth(t2), tr.getWidth(t3))) + 12;
        int h = 40;
        int x = (int) Math.round(sx - w / 2.0);
        int y = (int) Math.round(sy - h - 4);
        x = Math.max(2, Math.min(PROJ.width() - w - 2, x));
        y = Math.max(2, Math.min(PROJ.height() - h - 2, y));
        RenderUtil.shadow(ctx, x, y, w, h, 3, 2);
        RenderUtil.fillRounded(ctx, x, y, w, h, 3, 0xE60C1020);
        RenderUtil.outline(ctx, x, y, w, h, ColorUtil.withAlpha(accent, 160));
        ctx.drawText(tr, t1, x + 6, y + 4, accent, false);
        ctx.drawText(tr, t2, x + 6, y + 14, 0xFFFFFFFF, false);
        ctx.drawText(tr, t3, x + 6, y + 24, 0xFFB8C0D4, false);
        int barW = w - 12;
        ctx.fill(x + 6, y + h - 5, x + 6 + barW, y + h - 3, 0xFF262C40);
        ctx.fill(x + 6, y + h - 5, x + 6 + Math.max(1, barW * conf / 100), y + h - 3, confidenceColor(conf));
    }

    private static void drawTarget(DrawContext ctx, TextRenderer tr, ScanService svc, int accent) {
        double tx = svc.targetX();
        double ty = svc.targetY();
        double tz = svc.targetZ();
        double dx = tx - PROJ.eyeX();
        double dy = ty - PROJ.eyeY();
        double dz = tz - PROJ.eyeZ();
        int dist = (int) Math.sqrt(dx * dx + dy * dy + dz * dz);
        String text = "> " + svc.targetTitle() + "  " + dist + "m";
        int w = PROJ.width();
        int h = PROJ.height();
        int m = 14;

        boolean onScreen = PROJ.project(tx, ty, tz, P) && P[0] >= m && P[0] <= w - m && P[1] >= m && P[1] <= h - m;
        double x;
        double y;
        if (onScreen) {
            x = P[0];
            y = P[1];
        } else {
            PROJ.toCamera(tx, ty, tz, CAM);
            double ax = CAM[0];
            double ay = -CAM[1];
            double len = Math.hypot(ax, ay);
            if (len < 1e-6) {
                ax = 0;
                ay = 1;
                len = 1;
            }
            ax /= len;
            ay /= len;
            double sx = ax == 0 ? Double.MAX_VALUE : (w / 2.0 - m) / Math.abs(ax);
            double sy = ay == 0 ? Double.MAX_VALUE : (h / 2.0 - m) / Math.abs(ay);
            double s = Math.min(sx, sy);
            x = w / 2.0 + ax * s;
            y = h / 2.0 + ay * s;
        }
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);
        RenderUtil.fillRounded(ctx, ix - 5, iy - 5, 10, 10, 3, 0xFF000000);
        RenderUtil.fillRounded(ctx, ix - 4, iy - 4, 8, 8, 2, accent);
        int tw = tr.getWidth(text);
        int tx2 = Math.max(2, Math.min(w - tw - 2, ix - tw / 2));
        int ty2 = iy + (iy < h / 2 ? 9 : -18);
        ctx.fill(tx2 - 3, ty2 - 2, tx2 + tw + 3, ty2 + 10, 0xB00C1020);
        ctx.drawText(tr, text, tx2, ty2, 0xFFFFFFFF, false);
    }

    private static void drawProgress(DrawContext ctx, TextRenderer tr, ScanService svc) {
        String text = "Scanning chunks " + svc.progressDone() + "/" + svc.progressTotal();
        int w = Math.max(160, tr.getWidth(text) + 16);
        int x = (PROJ.width() - w) / 2;
        int y = 6;
        RenderUtil.fillRounded(ctx, x, y, w, 22, 4, 0xD00C1020);
        ctx.drawText(tr, text, x + (w - tr.getWidth(text)) / 2, y + 4, 0xFFFFFFFF, false);
        ctx.fill(x + 6, y + 15, x + w - 6, y + 18, 0xFF262C40);
        ctx.fill(x + 6, y + 15, x + 6 + Math.max(1, Math.round((w - 12) * svc.progress())), y + 18, 0xFF3B82F6);
    }
}
