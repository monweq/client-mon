package dev.monclient.client.hud;

import dev.monclient.client.core.MonClient;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.ModuleManager;
import dev.monclient.client.scan.BaseOverlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Draws every enabled {@link HudModule} each frame. */
public final class HudRenderer {
    private HudRenderer() {}

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;

        List<Module> modules = ModuleManager.INSTANCE.all();
        for (int i = 0; i < modules.size(); i++) {
            if (modules.get(i) instanceof HudModule hud && hud.isEnabled()) {
                try {
                    drawModule(ctx, mc, hud);
                } catch (Throwable t) {
                    MonClient.LOGGER.error("HUD module {} failed to render", hud.getName(), t);
                    hud.setEnabled(false);
                }
            }
        }
        BaseOverlay.render(ctx, mc);
    }

    /** Prepares, positions and draws one HUD module. Also used by the HUD editor. */
    public static void drawModule(DrawContext ctx, MinecraftClient mc, HudModule hud) {
        hud.prepare(mc);
        hud.resolvePosition(mc);
        hud.clampToScreen(mc);
        hud.draw(ctx, mc, hud.getHudX(), hud.getHudY());
    }
}
