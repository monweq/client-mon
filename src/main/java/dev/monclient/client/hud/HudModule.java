package dev.monclient.client.hud;

import com.google.gson.JsonObject;
import dev.monclient.client.module.Category;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.setting.BoolSetting;
import dev.monclient.client.module.setting.ColorSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/**
 * A module that draws a movable text box on the HUD. Subclasses only provide {@link #lines}.
 * Position is stored in scaled GUI pixels and edited with the HUD editor (drag and drop).
 */
public abstract class HudModule extends Module {
    protected static final int PAD = 3;
    protected static final int LINE_H = 10;

    protected final ColorSetting textColor = add(new ColorSetting("Color", "Text colour.", 0xFFFFFFFF));
    protected final BoolSetting background = add(new BoolSetting("Background", "Draw a translucent background box.", true));
    protected final BoolSetting shadow = add(new BoolSetting("Shadow", "Draw text with a shadow.", true));

    private int hudX;
    private int hudY;
    private boolean positioned;
    private int defaultX = 4;
    private int defaultY = 4;
    private List<String> cached = List.of();

    protected HudModule(String name, String description) {
        super(name, description, Category.HUD);
    }

    /**
     * Default position. A negative {@code x} is measured from the right screen edge and a negative
     * {@code y} from the bottom edge (resolved the first time the widget is drawn).
     */
    protected void defaultPosition(int x, int y) {
        this.defaultX = x;
        this.defaultY = y;
    }

    /** Lines to draw this frame. Called once per frame while enabled. */
    protected abstract List<String> lines(MinecraftClient mc);

    protected boolean alignRight() { return false; }

    protected int lineColor(int index) { return textColor.argb(); }

    /** Updates the cached content. Must be called before {@link #getWidth}/{@link #draw}. */
    public final void prepare(MinecraftClient mc) {
        List<String> l;
        try {
            l = lines(mc);
        } catch (RuntimeException e) {
            l = List.of("error");
        }
        cached = l == null ? List.of() : l;
    }

    public int getWidth(MinecraftClient mc) {
        int w = 0;
        for (String s : cached) w = Math.max(w, mc.textRenderer.getWidth(s));
        return w + PAD * 2;
    }

    public int getHeight(MinecraftClient mc) {
        return Math.max(1, cached.size()) * LINE_H + PAD * 2 - 2;
    }

    /** Draws the widget with its top-left corner at (x, y). */
    public void draw(DrawContext ctx, MinecraftClient mc, int x, int y) {
        int w = getWidth(mc);
        int h = getHeight(mc);
        if (background.on()) ctx.fill(x, y, x + w, y + h, 0x80000000);
        for (int i = 0; i < cached.size(); i++) {
            String s = cached.get(i);
            int tx = alignRight() ? x + w - PAD - mc.textRenderer.getWidth(s) : x + PAD;
            ctx.drawText(mc.textRenderer, s, tx, y + PAD + i * LINE_H - 1, lineColor(i), shadow.on());
        }
    }

    // ------------------------------------------------------------ position

    public int getHudX() { return hudX; }
    public int getHudY() { return hudY; }

    public void setHudPosition(int x, int y) {
        hudX = x;
        hudY = y;
        positioned = true;
        dev.monclient.client.core.MonClient.markConfigDirty();
    }

    /** Resolves default (edge-relative) positions the first time they are needed. */
    public void resolvePosition(MinecraftClient mc) {
        if (positioned) return;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        hudX = defaultX >= 0 ? defaultX : sw + defaultX - getWidth(mc);
        hudY = defaultY >= 0 ? defaultY : sh + defaultY - getHeight(mc);
        positioned = true;
    }

    /** Keeps the widget fully on screen. */
    public void clampToScreen(MinecraftClient mc) {
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        hudX = Math.max(0, Math.min(Math.max(0, sw - getWidth(mc)), hudX));
        hudY = Math.max(0, Math.min(Math.max(0, sh - getHeight(mc)), hudY));
    }

    @Override
    protected void resetExtra() {
        positioned = false;
    }

    @Override
    protected void writeExtra(JsonObject o) {
        if (positioned) {
            o.addProperty("hudX", hudX);
            o.addProperty("hudY", hudY);
        }
    }

    @Override
    protected void readExtra(JsonObject o) {
        if (o.has("hudX") && o.has("hudY") && o.get("hudX").isJsonPrimitive() && o.get("hudY").isJsonPrimitive()) {
            hudX = o.get("hudX").getAsInt();
            hudY = o.get("hudY").getAsInt();
            positioned = true;
        }
    }
}
