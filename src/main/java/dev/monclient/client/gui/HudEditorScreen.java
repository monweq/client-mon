package dev.monclient.client.gui;

import dev.monclient.client.hud.HudModule;
import dev.monclient.client.hud.HudRenderer;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.ModuleManager;
import dev.monclient.client.render.RenderUtil;
import dev.monclient.client.theme.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Drag-and-drop editor for HUD widget positions. Press Escape to leave. */
public final class HudEditorScreen extends Screen {
    private HudModule dragging;
    private int grabX;
    private int grabY;

    public HudEditorScreen() {
        super(Text.literal("HUD Editor"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private List<HudModule> enabledWidgets() {
        List<HudModule> out = new ArrayList<>();
        for (Module m : ModuleManager.INSTANCE.all()) {
            if (m instanceof HudModule h && h.isEnabled()) out.add(h);
        }
        return out;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ctx.fill(0, 0, width, height, 0x66000000);

        for (HudModule h : enabledWidgets()) {
            HudRenderer.drawModule(ctx, mc, h);
            int w = h.getWidth(mc);
            int ht = h.getHeight(mc);
            boolean hover = RenderUtil.inside(mouseX, mouseY, h.getHudX(), h.getHudY(), w, ht);
            RenderUtil.outline(ctx, h.getHudX() - 1, h.getHudY() - 1, w + 2, ht + 2,
                    h == dragging || hover ? Theme.accent() : 0x80FFFFFF);
            if (hover || h == dragging) {
                ctx.drawText(mc.textRenderer, h.getName(), h.getHudX(), Math.max(0, h.getHudY() - 11), 0xFFFFFFFF, true);
            }
        }

        String hint = "HUD Editor - drag widgets to move them. Enable more widgets in the ClickGUI. Esc to finish.";
        ctx.drawText(mc.textRenderer, hint, (width - mc.textRenderer.getWidth(hint)) / 2, height / 2, 0xFFFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        List<HudModule> widgets = enabledWidgets();
        for (int i = widgets.size() - 1; i >= 0; i--) {
            HudModule h = widgets.get(i);
            if (RenderUtil.inside(click.x(), click.y(), h.getHudX(), h.getHudY(), h.getWidth(mc), h.getHeight(mc))) {
                dragging = h;
                grabX = (int) click.x() - h.getHudX();
                grabY = (int) click.y() - h.getHudY();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging == null) return false;
        dragging.setHudPosition((int) click.x() - grabX, (int) click.y() - grabY);
        dragging.clampToScreen(MinecraftClient.getInstance());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging == null) return false;
        dragging.clampToScreen(MinecraftClient.getInstance());
        dragging.setHudPosition(dragging.getHudX(), dragging.getHudY());
        dragging = null;
        return true;
    }
}
