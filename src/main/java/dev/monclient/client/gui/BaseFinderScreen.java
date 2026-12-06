package dev.monclient.client.gui;

import dev.monclient.client.render.RenderUtil;
import dev.monclient.client.scan.BaseOverlay;
import dev.monclient.client.scan.ScanMarker;
import dev.monclient.client.scan.ScanService;
import dev.monclient.client.theme.Theme;
import dev.monclient.client.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Searchable list of Base Finder / Chunk Scanner results. Clicking a row sets the waypoint. */
public final class BaseFinderScreen extends Screen {
    private static final int ROW_H = 30;

    private boolean structuresTab;
    private boolean sortByDistance;
    private final StringBuilder search = new StringBuilder();
    private float scroll;
    private List<ScanMarker> shown = new ArrayList<>();

    private int px;
    private int py;
    private int pw;
    private int ph;
    private int listX;
    private int listY;
    private int listW;
    private int listH;
    // x, y, w, h
    private final int[] bBases = new int[4];
    private final int[] bStructs = new int[4];
    private final int[] bSort = new int[4];
    private final int[] bRescan = new int[4];
    private final int[] bClear = new int[4];

    public BaseFinderScreen() {
        super(Text.literal("Base Finder"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static boolean in(int[] r, double x, double y) {
        return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3];
    }

    private static void set(int[] r, int x, int y, int w, int h) {
        r[0] = x;
        r[1] = y;
        r[2] = w;
        r[3] = h;
    }

    private static String fit(TextRenderer tr, String s, int maxW) {
        if (tr.getWidth(s) <= maxW) return s;
        while (s.length() > 1 && tr.getWidth(s + "...") > maxW) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    private void rebuild(MinecraftClient mc) {
        List<? extends ScanMarker> src = structuresTab ? ScanService.INSTANCE.structures() : ScanService.INSTANCE.bases();
        String[] tokens = search.toString().toLowerCase(Locale.ROOT).trim().split("\\s+");
        shown = new ArrayList<>();
        for (ScanMarker m : src) {
            String hay = (m.title() + " " + (int) m.centerX() + " " + (int) m.centerY() + " " + (int) m.centerZ()
                    + " " + m.detail() + " " + m.confidence()).toLowerCase(Locale.ROOT);
            boolean ok = true;
            for (String t : tokens) {
                if (!t.isEmpty() && !hay.contains(t)) {
                    ok = false;
                    break;
                }
            }
            if (ok) shown.add(m);
        }
        if (sortByDistance && mc.player != null) {
            final double ex = mc.player.getX();
            final double ez = mc.player.getZ();
            shown.sort((a, b) -> Double.compare(d2(a, ex, ez), d2(b, ex, ez)));
        }
    }

    private static double d2(ScanMarker m, double ex, double ez) {
        double dx = m.centerX() - ex;
        double dz = m.centerZ() - ez;
        return dx * dx + dz * dz;
    }

    private void button(DrawContext ctx, TextRenderer tr, int[] r, String label, boolean active, int mx, int my) {
        boolean hv = in(r, mx, my);
        int bg = active ? ColorUtil.withAlpha(Theme.accent(), 200)
                : hv ? 0xFF2A3350 : 0xFF1A2038;
        RenderUtil.fillRounded(ctx, r[0], r[1], r[2], r[3], 4, bg);
        ctx.drawText(tr, label, r[0] + (r[2] - tr.getWidth(label)) / 2, r[1] + (r[3] - 8) / 2, Theme.TEXT, false);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        ScanService svc = ScanService.INSTANCE;
        rebuild(mc);

        ctx.fill(0, 0, width, height, 0x99000000);
        pw = Math.min(420, width - 16);
        ph = Math.min(330, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        RenderUtil.shadow(ctx, px, py, pw, ph, 6, 4);
        RenderUtil.fillRounded(ctx, px, py, pw, ph, 6, Theme.background());

        ctx.drawText(tr, "BASE FINDER", px + 10, py + 8, Theme.TEXT, false);
        String status = fit(tr, svc.statusText(), pw - 20);
        ctx.drawText(tr, status, px + 10, py + 21, Theme.TEXT_DIM, false);
        if (svc.isScanning()) {
            ctx.fill(px + 10, py + 33, px + pw - 10, py + 35, 0xFF262C40);
            ctx.fill(px + 10, py + 33, px + 10 + Math.max(1, Math.round((pw - 20) * svc.progress())), py + 35, Theme.accent());
        }

        // search box
        int sx = px + 10;
        int sy = py + 40;
        int sw = pw - 20;
        RenderUtil.fillRounded(ctx, sx, sy, sw, 16, 4, 0xFF141A2E);
        String q = search.length() == 0 ? "Search: type coordinates, 'tunnel', 'storage'..." : search.toString();
        ctx.drawText(tr, fit(tr, q + (search.length() > 0 && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : ""), sw - 12),
                sx + 6, sy + 4, search.length() == 0 ? 0xFF5E6682 : Theme.TEXT, false);

        // buttons
        int by = py + 60;
        set(bBases, px + 10, by, 56, 16);
        set(bStructs, px + 70, by, 74, 16);
        set(bClear, px + pw - 10 - 46, by, 46, 16);
        set(bRescan, bClear[0] - 4 - 52, by, 52, 16);
        set(bSort, bRescan[0] - 4 - 86, by, 86, 16);
        button(ctx, tr, bBases, "Bases", !structuresTab, mx, my);
        button(ctx, tr, bStructs, "Structures", structuresTab, mx, my);
        button(ctx, tr, bSort, sortByDistance ? "Sort: Distance" : "Sort: Confid.", false, mx, my);
        button(ctx, tr, bRescan, "Rescan", false, mx, my);
        button(ctx, tr, bClear, "Clear", false, mx, my);

        // list
        listX = px + 10;
        listY = py + 82;
        listW = pw - 20;
        listH = ph - 82 - 22;
        int total = shown.size() * ROW_H;
        float maxScroll = Math.max(0, total - listH);
        scroll = Math.max(0, Math.min(maxScroll, scroll));

        if (shown.isEmpty()) {
            String msg = svc.isScanning() ? "Scanning loaded chunks..."
                    : search.length() > 0 ? "No results match your search."
                    : "Nothing found in the loaded chunks yet. Walk around to load more, or lower Min Confidence.";
            ctx.drawText(tr, fit(tr, msg, listW), listX + 4, listY + 8, Theme.TEXT_DIM, false);
        }

        ctx.enableScissor(listX, listY, listX + listW, listY + listH);
        double ex = mc.player == null ? 0 : mc.player.getX();
        double ey = mc.player == null ? 0 : mc.player.getY();
        double ez = mc.player == null ? 0 : mc.player.getZ();
        for (int i = 0; i < shown.size(); i++) {
            int ry = listY + i * ROW_H - (int) scroll;
            if (ry + ROW_H < listY || ry > listY + listH) continue;
            ScanMarker m = shown.get(i);
            boolean hv = mx >= listX && mx < listX + listW && my >= Math.max(ry, listY) && my < Math.min(ry + ROW_H - 2, listY + listH);
            RenderUtil.fillRounded(ctx, listX, ry, listW, ROW_H - 3, 4, hv ? 0xFF222A47 : 0xFF161C32);
            int cc = BaseOverlay.confidenceColor(m.confidence());
            ctx.fill(listX, ry + 3, listX + 3, ry + ROW_H - 6, cc);
            double dx = m.centerX() - ex;
            double dy = m.centerY() - ey;
            double dz = m.centerZ() - ez;
            int dist = (int) Math.sqrt(dx * dx + dy * dy + dz * dz);
            String conf = m.confidence() + "%";
            String line1 = m.title() + "   X " + (int) Math.floor(m.centerX()) + "  Y " + (int) Math.floor(m.centerY())
                    + "  Z " + (int) Math.floor(m.centerZ());
            ctx.drawText(tr, fit(tr, line1, listW - 50), listX + 9, ry + 4, Theme.TEXT, false);
            ctx.drawText(tr, conf, listX + listW - 6 - tr.getWidth(conf), ry + 4, cc, false);
            String distText = dist + " m";
            ctx.drawText(tr, distText, listX + listW - 6 - tr.getWidth(distText), ry + 15, Theme.TEXT_DIM, false);
            ctx.drawText(tr, fit(tr, m.detail(), listW - 60 - tr.getWidth(distText)), listX + 9, ry + 15, Theme.TEXT_DIM, false);
        }
        ctx.disableScissor();

        ctx.drawText(tr, "Click a result to set a waypoint  |  Esc to close", px + 10, py + ph - 14, 0xFF5E6682, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double x = click.x();
        double y = click.y();
        if (click.button() == 0) {
            if (in(bBases, x, y)) {
                structuresTab = false;
                scroll = 0;
                return true;
            }
            if (in(bStructs, x, y)) {
                structuresTab = true;
                scroll = 0;
                return true;
            }
            if (in(bSort, x, y)) {
                sortByDistance = !sortByDistance;
                return true;
            }
            if (in(bRescan, x, y)) {
                ScanService.INSTANCE.rescan();
                return true;
            }
            if (in(bClear, x, y)) {
                ScanService.INSTANCE.clear();
                ScanService.INSTANCE.clearTarget();
                return true;
            }
            if (x >= listX && x < listX + listW && y >= listY && y < listY + listH) {
                int idx = (int) ((y - listY + scroll) / ROW_H);
                if (idx >= 0 && idx < shown.size()) {
                    ScanService.INSTANCE.setTarget(shown.get(idx));
                    close();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll -= (float) (verticalAmount * ROW_H);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (search.length() > 0) search.deleteCharAt(search.length() - 1);
            return true;
        }
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && !shown.isEmpty()) {
            ScanService.INSTANCE.setTarget(shown.get(0));
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        int cp = input.codepoint();
        if (cp >= 32 && cp != 127 && search.length() < 40) {
            search.appendCodePoint(cp);
            scroll = 0;
            return true;
        }
        return super.charTyped(input);
    }
}
