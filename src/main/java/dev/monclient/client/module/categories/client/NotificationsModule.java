package dev.monclient.client.module.categories.client;

import dev.monclient.client.hud.HudModule;
import dev.monclient.client.hud.NotificationManager;
import net.minecraft.client.MinecraftClient;

import java.util.List;

/** Shows module toggle messages and warnings on the HUD. */
public final class NotificationsModule extends HudModule {
    public NotificationsModule() {
        super("Notifications", "Shows short messages such as module toggles and warnings.");
        defaultPosition(4, -48);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        List<String> active = NotificationManager.active();
        return active.isEmpty() ? List.of() : active;
    }

    @Override
    public int getWidth(MinecraftClient mc) {
        return super.getWidth(mc);
    }

    @Override
    public void draw(net.minecraft.client.gui.DrawContext ctx, MinecraftClient mc, int x, int y) {
        // Draw nothing when there are no active notifications (avoids an empty box).
        if (NotificationManager.active().isEmpty()) return;
        super.draw(ctx, mc, x, y);
    }
}
