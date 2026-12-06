package dev.monclient.client.gui;

import dev.monclient.client.config.ConfigManager;
import dev.monclient.client.core.MonClient;
import dev.monclient.client.keybind.KeyNames;
import dev.monclient.client.module.Category;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.ModuleManager;
import dev.monclient.client.module.categories.client.ClickGuiModule;
import dev.monclient.client.module.setting.BoolSetting;
import dev.monclient.client.module.setting.ButtonSetting;
import dev.monclient.client.module.setting.ColorSetting;
import dev.monclient.client.module.setting.DoubleSetting;
import dev.monclient.client.module.setting.EnumSetting;
import dev.monclient.client.module.setting.IntSetting;
import dev.monclient.client.module.setting.Setting;
import dev.monclient.client.module.setting.TextSetting;
import dev.monclient.client.render.RenderUtil;
import dev.monclient.client.theme.Theme;
import dev.monclient.client.util.ColorUtil;
import dev.monclient.client.util.Easing;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

/**
 * The animated ClickGUI.
 *
 * <p>Rendering is immediate-mode: while drawing, every clickable rectangle is recorded as a {@link Hit}
 * (already clipped to its panel), and mouse events are dispatched against that list, topmost first.
 * This keeps drawing and hit-testing in a single code path.
 *
 * <p>Controls: left-click toggles a module, right-click expands its settings, middle-click binds a key.
 * In settings: right-click resets (colour/text/slider) or cycles backwards (enum). Typing filters modules.
 */
public final class ClickGuiScreen extends Screen {
    private static final int PANEL_W = 130;
    private static final int HEADER_H = 18;
    private static final int ROW_H = 15;
    private static final int SET_H = 14;
    private static final int PAD = 2;
    private static final int BASE_ROWS = 3; // bind, favorite, ArrayList

    private static final class Panel {
        final String id;
        final Category category; // null = favorites
        final int index;
        int x;
        int y;
        boolean collapsed;
        float scroll;
        int bodyX;
        int bodyY;
        int bodyW;
        int bodyH;

        Panel(String id, Category category, int index) {
            this.id = id;
            this.category = category;
            this.index = index;
        }
    }

    private static final class Anim {
        float toggle;
        float expand;
        float fav;
        float list;
    }

    private record Hit(int x1, int y1, int x2, int y2, IntConsumer click, DoubleConsumer drag) {
        boolean contains(double mx, double my) {
            return mx >= x1 && mx < x2 && my >= y1 && my < y2;
        }
    }

    private final List<Panel> panels = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private final Map<Module, Anim> anims = new HashMap<>();
    private final Map<Setting<?>, Float> boolAnims = new IdentityHashMap<>();
    private final Set<Module> expanded = new HashSet<>();
    private final StringBuilder search = new StringBuilder();
    private final StringBuilder editBuf = new StringBuilder();

    private Setting<?> editing;
    private Module binding;
    private Panel dragPanel;
    private int dragOffX;
    private int dragOffY;
    private Hit activeDrag;
    private double clickX;
    private double clickY;
    private float openAnim;
    private long lastNs;
    private List<String> tooltip;

    public ClickGuiScreen() {
        super(Text.literal("MON CLIENT"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // ------------------------------------------------------------------ setup

    @Override
    protected void init() {
        if (!panels.isEmpty()) return; // keep state across window resizes

        List<Panel> created = new ArrayList<>();
        int idx = 0;
        created.add(new Panel("Favorites", null, idx++));
        for (Category c : Category.values()) {
            if (!ModuleManager.INSTANCE.inCategory(c).isEmpty()) {
                created.add(new Panel(c.getDisplayName(), c, idx++));
            }
        }

        int x = 10;
        int y = 32;
        for (Panel p : created) {
            ConfigManager.PanelState st = ConfigManager.getPanel(p.id);
            if (st != null) {
                p.x = st.x();
                p.y = st.y();
                p.collapsed = st.collapsed();
            } else {
                if (x + PANEL_W > width - 10 && x > 10) {
                    x = 10;
                    y += 160;
                }
                p.x = x;
                p.y = y;
                x += PANEL_W + 8;
            }
            clampPanel(p);
        }
        panels.addAll(created);
    }

    private void clampPanel(Panel p) {
        p.x = Math.max(0, Math.min(Math.max(0, width - PANEL_W), p.x));
        p.y = Math.max(0, Math.min(Math.max(0, height - HEADER_H), p.y));
    }

    // ------------------------------------------------------------------ helpers

    private Anim anim(Module m) {
        return anims.computeIfAbsent(m, k -> {
            Anim a = new Anim();
            a.toggle = m.isEnabled() ? 1f : 0f;
            a.fav = m.isFavorite() ? 1f : 0f;
            a.list = m.isShownInArrayList() ? 1f : 0f;
            return a;
        });
    }

    private List<Module> modulesFor(Panel p) {
        List<Module> base = p.category == null
                ? ModuleManager.INSTANCE.favorites()
                : ModuleManager.INSTANCE.inCategory(p.category);
        if (search.length() == 0) return base;
        String q = search.toString().toLowerCase(Locale.ROOT);
        List<Module> out = new ArrayList<>();
        for (Module m : base) {
            if (m.getName().toLowerCase(Locale.ROOT).contains(q)
                    || m.getDescription().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(m);
            }
        }
        return out;
    }

    private static int settingsHeight(Module m) {
        return (BASE_ROWS + m.getSettings().size()) * SET_H;
    }

    private static String fitHead(TextRenderer tr, String s, int maxW) {
        if (maxW <= 0) return "";
        if (tr.getWidth(s) <= maxW) return s;
        String t = s;
        while (!t.isEmpty() && tr.getWidth(t + "..") > maxW) t = t.substring(0, t.length() - 1);
        return t + "..";
    }

    private static String fitTail(TextRenderer tr, String s, int maxW) {
        String t = s;
        while (!t.isEmpty() && tr.getWidth(t) > maxW) t = t.substring(1);
        return t;
    }

    private static List<String> wrap(TextRenderer tr, String text, int maxW) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = cur.length() == 0 ? word : cur + " " + word;
            if (tr.getWidth(candidate) > maxW && cur.length() > 0) {
                lines.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(candidate);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    private void setTooltip(String text) {
        if (text == null || text.isEmpty()) return;
        tooltip = wrap(MinecraftClient.getInstance().textRenderer, text, 200);
    }

    private static boolean inClip(double mx, double my, int[] clip) {
        return mx >= clip[0] && mx < clip[2] && my >= clip[1] && my < clip[3];
    }

    private static boolean hov(double mx, double my, int x, int y, int w, int h, int[] clip) {
        return inClip(mx, my, clip) && RenderUtil.inside(mx, my, x, y, w, h);
    }

    private void addHit(int x, int y, int w, int h, int[] clip, IntConsumer click, DoubleConsumer drag) {
        int x1 = Math.max(x, clip[0]);
        int y1 = Math.max(y, clip[1]);
        int x2 = Math.min(x + w, clip[2]);
        int y2 = Math.min(y + h, clip[3]);
        if (x1 >= x2 || y1 >= y2) return;
        hits.add(new Hit(x1, y1, x2, y2, click, drag));
    }

    private static int[] intersect(int[] a, int[] b) {
        int x1 = Math.max(a[0], b[0]);
        int y1 = Math.max(a[1], b[1]);
        int x2 = Math.min(a[2], b[2]);
        int y2 = Math.min(a[3], b[3]);
        return x1 < x2 && y1 < y2 ? new int[]{x1, y1, x2, y2} : null;
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;

        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (now - lastNs) / 1_000_000_000f);
        lastNs = now;
        float speed = Theme.animSpeed();
        openAnim = Easing.smooth(openAnim, 1f, dt, 9f * speed);

        hits.clear();
        tooltip = null;
        for (Panel p : panels) p.bodyH = 0;

        ctx.fill(0, 0, width, height, ColorUtil.argb(Math.round(150 * openAnim), 0, 0, 0));

        drawTopBar(ctx, tr, mx, my);

        int slide = Math.round((1f - Easing.easeOutCubic(openAnim)) * -16f);
        for (Panel p : panels) {
            List<Module> mods = modulesFor(p);
            if (mods.isEmpty() && (p.category == null || search.length() > 0)) continue;
            drawPanel(ctx, tr, p, mods, mx, my, dt, speed, slide);
        }

        drawFooter(ctx, tr);

        if (tooltip != null && Theme.tooltips() && dragPanel == null) drawTooltip(ctx, tr, mx, my);
    }

    private void drawTopBar(DrawContext ctx, TextRenderer tr, int mx, int my) {
        int bw = 320;
        int bx = (width - bw) / 2;
        int by = 5;
        int bh = 18;
        int r = Theme.cornerRadius();
        if (Theme.shadows()) RenderUtil.shadow(ctx, bx, by, bw, bh, r, 3);
        RenderUtil.fillRounded(ctx, bx, by, bw, bh, r, Theme.background());

        boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
        String shown;
        int color;
        if (search.length() == 0) {
            shown = "Type to search modules...";
            color = Theme.TEXT_DIM;
        } else {
            shown = fitTail(tr, search + (blink ? "_" : ""), 210);
            color = Theme.TEXT;
        }
        ctx.drawText(tr, shown, bx + 8, by + 5, color, false);

        int btnW = 86;
        int btnX = bx + bw - btnW - 3;
        boolean hv = RenderUtil.inside(mx, my, btnX, by + 2, btnW, bh - 4);
        RenderUtil.fillRounded(ctx, btnX, by + 2, btnW, bh - 4, Math.max(0, r - 1),
                hv ? ColorUtil.withAlpha(Theme.accent(), 200) : ColorUtil.withAlpha(Theme.accent(), 110));
        String label = "HUD Editor";
        ctx.drawText(tr, label, btnX + (btnW - tr.getWidth(label)) / 2, by + 5, Theme.TEXT, false);
        int[] clip = {0, 0, width, height};
        addHit(btnX, by + 2, btnW, bh - 4, clip, b -> {
            commitEdit();
            MinecraftClient.getInstance().setScreen(new HudEditorScreen());
        }, null);
        if (hv) setTooltip("Drag and drop HUD widgets to where you want them.");
    }

    private void drawFooter(DrawContext ctx, TextRenderer tr) {
        String text = "MON CLIENT " + MonClient.getVersion() + "  |  Profile: " + ConfigManager.getActiveProfile()
                + "  |  Left: toggle  Right: settings  Middle: bind key  |  Esc / Right Shift: close";
        ctx.drawText(tr, fitHead(tr, text, width - 16), 8, height - 12,
                ColorUtil.scaleAlpha(Theme.TEXT_DIM, openAnim), false);
    }

    private void drawTooltip(DrawContext ctx, TextRenderer tr, int mx, int my) {
        int w = 0;
        for (String l : tooltip) w = Math.max(w, tr.getWidth(l));
        int h = tooltip.size() * 10 + 6;
        int x = Math.min(mx + 10, width - w - 10);
        int y = Math.min(my + 12, height - h - 4);
        RenderUtil.fillRounded(ctx, x, y, w + 8, h, 3, 0xF0101218);
        RenderUtil.outline(ctx, x, y, w + 8, h, ColorUtil.withAlpha(Theme.accent(), 140));
        for (int i = 0; i < tooltip.size(); i++) {
            ctx.drawText(tr, tooltip.get(i), x + 4, y + 4 + i * 10, Theme.TEXT, false);
        }
    }

    private void drawPanel(DrawContext ctx, TextRenderer tr, Panel p, List<Module> mods,
                           int mx, int my, float dt, float speed, int slide) {
        int x = p.x;
        int y = p.y + slide;
        int r = Theme.cornerRadius();

        int contentH = 0;
        for (Module m : mods) contentH += ROW_H + Math.round(settingsHeight(m) * anim(m).expand);

        int maxBody = Math.max(ROW_H, height - (y + HEADER_H) - 22);
        int bodyH = p.collapsed ? 0 : Math.min(contentH, maxBody);
        int totalH = HEADER_H + (bodyH > 0 ? bodyH + 3 : 0);
        p.scroll = Math.max(0f, Math.min((float) Math.max(0, contentH - bodyH), p.scroll));
        p.bodyX = x;
        p.bodyY = y + HEADER_H;
        p.bodyW = PANEL_W;
        p.bodyH = bodyH;

        if (Theme.shadows()) RenderUtil.shadow(ctx, x, y, PANEL_W, totalH, r, 4);
        RenderUtil.fillRounded(ctx, x, y, PANEL_W, totalH, r, Theme.background());
        RenderUtil.fillRounded(ctx, x, y, PANEL_W, HEADER_H, r, Theme.header());
        ctx.fill(x, y + HEADER_H / 2, x + PANEL_W, y + HEADER_H, Theme.header());
        ctx.fill(x + 4, y + HEADER_H - 1, x + PANEL_W - 4, y + HEADER_H, Theme.accent(p.index * 0.12f));
        ctx.drawText(tr, p.id, x + 7, y + (HEADER_H - 8) / 2, Theme.TEXT, false);
        String marker = p.collapsed ? "+" : "-";
        ctx.drawText(tr, marker, x + PANEL_W - 10, y + (HEADER_H - 8) / 2, Theme.TEXT_DIM, false);

        int[] full = {0, 0, width, height};
        // Blocker so clicks never fall through to panels underneath.
        addHit(x, y, PANEL_W, totalH, full, b -> {}, null);
        addHit(x, y, PANEL_W, HEADER_H, full, b -> {
            if (b == 0) {
                dragPanel = p;
                dragOffX = (int) clickX - p.x;
                dragOffY = (int) clickY - p.y;
                panels.remove(p);
                panels.add(p); // bring to front
            } else if (b == 1) {
                p.collapsed = !p.collapsed;
                ConfigManager.setPanel(p.id, p.x, p.y, p.collapsed);
            }
        }, null);
        if (RenderUtil.inside(mx, my, x, y, PANEL_W, HEADER_H)) {
            setTooltip("Drag to move. Right-click to collapse. Scroll to see more modules.");
        }

        if (bodyH <= 0) return;

        int[] clip = {x, y + HEADER_H, x + PANEL_W, y + HEADER_H + bodyH};
        ctx.enableScissor(clip[0], clip[1], clip[2], clip[3]);
        int cy = y + HEADER_H - Math.round(p.scroll);
        for (Module m : mods) cy = drawModule(ctx, tr, m, x, cy, clip, mx, my, dt, speed);
        ctx.disableScissor();
    }

    private int drawModule(DrawContext ctx, TextRenderer tr, Module m, int px, int cy, int[] clip,
                           int mx, int my, float dt, float speed) {
        Anim a = anim(m);
        a.toggle = Easing.smooth(a.toggle, m.isEnabled() ? 1f : 0f, dt, 14f * speed);
        a.expand = Easing.smooth(a.expand, expanded.contains(m) ? 1f : 0f, dt, 12f * speed);

        int x = px + PAD;
        int w = PANEL_W - PAD * 2;

        if (cy + ROW_H > clip[1] && cy < clip[3]) {
            boolean hv = hov(mx, my, x, cy, w, ROW_H, clip);
            int accent = Theme.accent((cy % 400) / 400f);
            if (a.toggle > 0.01f) {
                RenderUtil.fillRounded(ctx, x, cy, w, ROW_H - 1, 3, ColorUtil.withAlpha(accent, Math.round(85 * a.toggle)));
                ctx.fill(x, cy + 3, x + 2, cy + ROW_H - 4, ColorUtil.withAlpha(accent, Math.round(255 * a.toggle)));
            }
            if (hv) RenderUtil.fillRounded(ctx, x, cy, w, ROW_H - 1, 3, 0x1CFFFFFF);

            int textColor = ColorUtil.lerp(Theme.TEXT_DIM, Theme.TEXT, a.toggle);
            String suffix = (m.isFavorite() ? "* " : "") + (expanded.contains(m) ? "v" : ">");
            int suffixW = tr.getWidth(suffix);
            ctx.drawText(tr, fitHead(tr, m.getName(), w - suffixW - 14), x + 7, cy + (ROW_H - 8) / 2, textColor, false);
            ctx.drawText(tr, suffix, x + w - suffixW - 4, cy + (ROW_H - 8) / 2, Theme.TEXT_DIM, false);

            addHit(x, cy, w, ROW_H, clip, b -> {
                if (b == 0) {
                    m.onGuiClick();
                } else if (b == 1) {
                    if (!expanded.remove(m)) expanded.add(m);
                } else if (b == 2) {
                    binding = m;
                    editing = null;
                }
            }, null);
            if (hv) setTooltip(m.getDescription());
        }
        cy += ROW_H;

        int visH = Math.round(settingsHeight(m) * a.expand);
        if (visH > 0) {
            int[] sclip = intersect(clip, new int[]{px, cy, px + PANEL_W, cy + visH});
            if (sclip != null) {
                ctx.enableScissor(sclip[0], sclip[1], sclip[2], sclip[3]);
                drawSettings(ctx, tr, m, a, px, cy, sclip, mx, my, dt, speed);
                ctx.disableScissor();
            }
            cy += visH;
        }
        return cy;
    }

    private void drawSettings(DrawContext ctx, TextRenderer tr, Module m, Anim a, int px, int y0, int[] clip,
                              int mx, int my, float dt, float speed) {
        int x = px + PAD;
        int w = PANEL_W - PAD * 2;
        int y = y0;

        // --- Bind row
        boolean hv = hov(mx, my, x, y, w, SET_H, clip);
        if (hv) ctx.fill(x, y, x + w, y + SET_H, 0x14FFFFFF);
        ctx.drawText(tr, "Bind", x + 8, y + (SET_H - 8) / 2, Theme.TEXT_DIM, false);
        String bindText = binding == m ? "press a key..." : KeyNames.name(m.getKey());
        ctx.drawText(tr, bindText, x + w - 6 - tr.getWidth(bindText), y + (SET_H - 8) / 2, Theme.accent(), false);
        addHit(x, y, w, SET_H, clip, b -> {
            if (b == 0) {
                binding = m;
                editing = null;
            } else if (b == 1) {
                m.setKey(-1);
            }
        }, null);
        if (hv) setTooltip("Click, then press a key to bind it. Right-click clears the bind. Backspace while binding also clears.");
        y += SET_H;

        // --- Favorite row
        a.fav = Easing.smooth(a.fav, m.isFavorite() ? 1f : 0f, dt, 14f * speed);
        hv = hov(mx, my, x, y, w, SET_H, clip);
        if (hv) ctx.fill(x, y, x + w, y + SET_H, 0x14FFFFFF);
        ctx.drawText(tr, "Favorite", x + 8, y + (SET_H - 8) / 2, Theme.TEXT_DIM, false);
        drawPill(ctx, x + w - 26, y + (SET_H - 9) / 2, a.fav);
        addHit(x, y, w, SET_H, clip, b -> m.setFavorite(!m.isFavorite()), null);
        if (hv) setTooltip("Favorites appear in the Favorites panel for quick access.");
        y += SET_H;

        // --- ArrayList row
        a.list = Easing.smooth(a.list, m.isShownInArrayList() ? 1f : 0f, dt, 14f * speed);
        hv = hov(mx, my, x, y, w, SET_H, clip);
        if (hv) ctx.fill(x, y, x + w, y + SET_H, 0x14FFFFFF);
        ctx.drawText(tr, "In ArrayList", x + 8, y + (SET_H - 8) / 2, Theme.TEXT_DIM, false);
        drawPill(ctx, x + w - 26, y + (SET_H - 9) / 2, a.list);
        addHit(x, y, w, SET_H, clip, b -> m.setShownInArrayList(!m.isShownInArrayList()), null);
        if (hv) setTooltip("Show this module in the ArrayList HUD widget while it is enabled.");
        y += SET_H;

        // --- module settings
        for (Setting<?> s : m.getSettings()) {
            drawSetting(ctx, tr, s, x, y, w, clip, mx, my, dt, speed);
            y += SET_H;
        }
    }

    private void drawPill(DrawContext ctx, int x, int y, float t) {
        int bg = ColorUtil.lerp(0xFF3A3F4B, Theme.accent(), t);
        RenderUtil.fillRounded(ctx, x, y, 20, 9, 4, bg);
        int knobX = x + 1 + Math.round(t * 11f);
        RenderUtil.fillRounded(ctx, knobX, y + 1, 7, 7, 3, 0xFFFFFFFF);
    }

    private void drawSetting(DrawContext ctx, TextRenderer tr, Setting<?> s, int x, int y, int w, int[] clip,
                             int mx, int my, float dt, float speed) {
        boolean hv = hov(mx, my, x, y, w, SET_H, clip);
        if (hv) ctx.fill(x, y, x + w, y + SET_H, 0x14FFFFFF);
        int ty = y + (SET_H - 8) / 2;
        String name = s.getName();

        if (s instanceof ButtonSetting bs) {
            RenderUtil.fillRounded(ctx, x + 6, y + 1, w - 12, SET_H - 2, 4,
                    ColorUtil.withAlpha(Theme.accent(), hv ? 190 : 110));
            ctx.drawText(tr, name, x + (w - tr.getWidth(name)) / 2, ty, Theme.TEXT, false);
            addHit(x, y, w, SET_H, clip, btn -> {
                if (btn == 0) bs.run();
            }, null);
            return;
        }
        if (s instanceof BoolSetting b) {
            float t = Easing.smooth(boolAnims.getOrDefault(b, b.on() ? 1f : 0f), b.on() ? 1f : 0f, dt, 14f * speed);
            boolAnims.put(b, t);
            ctx.drawText(tr, fitHead(tr, name, w - 40), x + 8, ty, Theme.TEXT, false);
            drawPill(ctx, x + w - 26, y + (SET_H - 9) / 2, t);
            addHit(x, y, w, SET_H, clip, btn -> {
                if (btn == 0) b.toggle();
                else if (btn == 1) b.reset();
            }, null);
        } else if (s instanceof IntSetting i) {
            drawSlider(ctx, tr, name, s.display(), i.fraction(), x, y, w, ty);
            final int fx = x;
            final int fw = w;
            addHit(x, y, w, SET_H, clip, btn -> {
                if (btn == 0) i.setFraction((float) ((clickX - fx) / fw));
                else if (btn == 1) i.reset();
            }, mouseX -> i.setFraction((float) ((mouseX - fx) / fw)));
        } else if (s instanceof DoubleSetting d) {
            drawSlider(ctx, tr, name, s.display(), d.fraction(), x, y, w, ty);
            final int fx = x;
            final int fw = w;
            addHit(x, y, w, SET_H, clip, btn -> {
                if (btn == 0) d.setFraction((float) ((clickX - fx) / fw));
                else if (btn == 1) d.reset();
            }, mouseX -> d.setFraction((float) ((mouseX - fx) / fw)));
        } else if (s instanceof EnumSetting<?> e) {
            String value = e.display();
            int vw = tr.getWidth(value);
            ctx.drawText(tr, fitHead(tr, name, w - vw - 18), x + 8, ty, Theme.TEXT, false);
            ctx.drawText(tr, value, x + w - 6 - vw, ty, Theme.accent(), false);
            addHit(x, y, w, SET_H, clip, btn -> {
                if (btn == 0) e.cycle(true);
                else if (btn == 1) e.cycle(false);
            }, null);
            if (hv) setTooltip(s.getDescription() + " (left/right click to cycle)");
            return;
        } else if (s instanceof ColorSetting c) {
            if (editing == s) {
                drawEditField(ctx, tr, x, y, w, ty);
            } else {
                ctx.drawText(tr, fitHead(tr, name, w - 34), x + 8, ty, Theme.TEXT, false);
                RenderUtil.fillRounded(ctx, x + w - 24, y + 3, 18, SET_H - 6, 2, 0xFF000000);
                RenderUtil.fillRounded(ctx, x + w - 23, y + 4, 16, SET_H - 8, 2, c.argb() | 0xFF000000);
            }
            addHit(x, y, w, SET_H, clip, btn -> {
                if (btn == 0) startEdit(s);
                else if (btn == 1) s.reset();
            }, null);
            if (hv) setTooltip(s.getDescription() + " Current: " + c.display() + ". Click to type a hex colour.");
            return;
        } else if (s instanceof TextSetting t) {
            if (editing == s) {
                drawEditField(ctx, tr, x, y, w, ty);
            } else {
                int labelW = Math.min(tr.getWidth(name), w / 2);
                ctx.drawText(tr, fitHead(tr, name, labelW), x + 8, ty, Theme.TEXT, false);
                String v = fitHead(tr, t.get(), w - labelW - 24);
                ctx.drawText(tr, v, x + w - 6 - tr.getWidth(v), ty, Theme.accent(), false);
            }
            addHit(x, y, w, SET_H, clip, btn -> {
                if (btn == 0) startEdit(s);
                else if (btn == 1) s.reset();
            }, null);
        }
        if (hv) setTooltip(s.getDescription());
    }

    private void drawSlider(DrawContext ctx, TextRenderer tr, String name, String value, float fraction,
                            int x, int y, int w, int ty) {
        int fillW = Math.round((w - 2) * Easing.clamp01(fraction));
        if (fillW > 0) ctx.fill(x + 1, y + 1, x + 1 + fillW, y + SET_H - 1, ColorUtil.withAlpha(Theme.accent(), 95));
        int vw = tr.getWidth(value);
        ctx.drawText(tr, fitHead(tr, name, w - vw - 18), x + 8, ty, Theme.TEXT, false);
        ctx.drawText(tr, value, x + w - 6 - vw, ty, Theme.TEXT_DIM, false);
    }

    private void drawEditField(DrawContext ctx, TextRenderer tr, int x, int y, int w, int ty) {
        ctx.fill(x + 1, y + 1, x + w - 1, y + SET_H - 1, 0xFF05060A);
        boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
        String text = fitTail(tr, editBuf + (blink ? "_" : " "), w - 14);
        ctx.drawText(tr, text, x + 6, ty, Theme.TEXT, false);
    }

    // ------------------------------------------------------------------ editing

    private void startEdit(Setting<?> s) {
        commitEdit();
        editing = s;
        binding = null;
        editBuf.setLength(0);
        if (s instanceof ColorSetting c) editBuf.append(ColorUtil.toHex(c.argb()));
        else if (s instanceof TextSetting t) editBuf.append(t.get());
    }

    private void commitEdit() {
        if (editing == null) return;
        if (editing instanceof ColorSetting c) {
            Integer v = ColorUtil.parseHex(editBuf.toString());
            if (v != null) c.set(v);
            else MonClient.notify("Invalid colour. Use #RRGGBB or #AARRGGBB.");
        } else if (editing instanceof TextSetting t) {
            t.set(editBuf.toString());
        }
        editing = null;
    }

    private int editLimit() {
        if (editing instanceof TextSetting t) return t.getMaxLength();
        return 9;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        clickX = click.x();
        clickY = click.y();
        int button = click.button();

        // Clicking anywhere commits an open text field; clicking the same field again re-opens it.
        commitEdit();
        if (binding != null) binding = null;

        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.contains(click.x(), click.y())) {
                h.click().accept(button);
                activeDrag = h.drag() != null ? h : null;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragPanel != null) {
            dragPanel.x = (int) click.x() - dragOffX;
            dragPanel.y = (int) click.y() - dragOffY;
            clampPanel(dragPanel);
            return true;
        }
        if (activeDrag != null && activeDrag.drag() != null) {
            activeDrag.drag().accept(click.x());
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        boolean handled = false;
        if (dragPanel != null) {
            ConfigManager.setPanel(dragPanel.id, dragPanel.x, dragPanel.y, dragPanel.collapsed);
            dragPanel = null;
            handled = true;
        }
        if (activeDrag != null) {
            activeDrag = null;
            handled = true;
        }
        return handled || super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        for (int i = panels.size() - 1; i >= 0; i--) {
            Panel p = panels.get(i);
            if (p.bodyH > 0 && RenderUtil.inside(mouseX, mouseY, p.bodyX, p.bodyY, p.bodyW, p.bodyH)) {
                p.scroll -= (float) verticalAmount * ROW_H * 1.5f;
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();

        if (binding != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                binding = null; // cancel
            } else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
                binding.setKey(-1);
                binding = null;
            } else {
                binding.setKey(key);
                binding = null;
            }
            return true;
        }

        if (editing != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                commitEdit();
            } else if (key == GLFW.GLFW_KEY_ESCAPE) {
                editing = null;
            } else if (key == GLFW.GLFW_KEY_BACKSPACE && editBuf.length() > 0) {
                editBuf.setLength(editBuf.length() - 1);
            }
            return true;
        }

        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (search.length() > 0) search.setLength(0);
            else close();
            return true;
        }

        ClickGuiModule gui = ClickGuiModule.INSTANCE;
        if (gui != null && key == gui.getKey() && KeyNames.name(key).length() > 1) {
            close(); // non-printable toggle key (default Right Shift) closes the menu
            return true;
        }

        if (key == GLFW.GLFW_KEY_BACKSPACE && search.length() > 0) {
            search.setLength(search.length() - 1);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        int cp = input.codepoint();
        if (cp < 32 || cp == 127) return false;
        String s = new String(Character.toChars(cp));
        if (binding != null) return true;
        if (editing != null) {
            if (editBuf.length() < editLimit()) editBuf.append(s);
            return true;
        }
        if (search.length() < 32) search.append(s);
        return true;
    }

    @Override
    public void removed() {
        commitEdit();
        ConfigManager.markDirty();
        super.removed();
    }
}
