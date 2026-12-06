package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import dev.monclient.client.render.RenderUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

import java.util.List;

/** On-screen WASD + space display reflecting the game's movement keys. */
public final class KeystrokesModule extends HudModule {
    private static final int BOX = 17;
    private static final int GAP = 2;

    public KeystrokesModule() {
        super("Keystrokes", "Shows which movement keys are held.");
        defaultPosition(-8, -80);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        return List.of();
    }

    @Override
    public int getWidth(MinecraftClient mc) {
        return BOX * 3 + GAP * 2;
    }

    @Override
    public int getHeight(MinecraftClient mc) {
        return BOX * 2 + 10 + GAP * 2;
    }

    @Override
    public void draw(DrawContext ctx, MinecraftClient mc, int x, int y) {
        key(ctx, mc, "W", mc.options.forwardKey, x + BOX + GAP, y, BOX, BOX);
        key(ctx, mc, "A", mc.options.leftKey, x, y + BOX + GAP, BOX, BOX);
        key(ctx, mc, "S", mc.options.backKey, x + BOX + GAP, y + BOX + GAP, BOX, BOX);
        key(ctx, mc, "D", mc.options.rightKey, x + (BOX + GAP) * 2, y + BOX + GAP, BOX, BOX);
        key(ctx, mc, "-----", mc.options.jumpKey, x, y + (BOX + GAP) * 2, getWidth(mc), 10);
    }

    private void key(DrawContext ctx, MinecraftClient mc, String label, KeyBinding binding, int x, int y, int w, int h) {
        boolean down = binding.isPressed();
        int bg = down ? 0xCCFFFFFF : 0x80000000;
        int fg = down ? 0xFF111111 : textColor.argb();
        if (background.on()) RenderUtil.fillRounded(ctx, x, y, w, h, 2, bg);
        int tx = x + (w - mc.textRenderer.getWidth(label)) / 2;
        ctx.drawText(mc.textRenderer, label, tx, y + (h - 8) / 2, fg, false);
    }
}
