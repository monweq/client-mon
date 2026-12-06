package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

import java.util.List;
import java.util.Locale;

public final class DirectionModule extends HudModule {
    public DirectionModule() {
        super("Direction", "Shows the direction you are facing and your yaw/pitch.");
        defaultPosition(4, 86);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        if (mc.player == null) return List.of();
        float yaw = MathHelper.wrapDegrees(mc.player.getYaw());
        float pitch = mc.player.getPitch();
        String dir = mc.player.getHorizontalFacing().asString();
        dir = Character.toUpperCase(dir.charAt(0)) + dir.substring(1);
        return List.of(String.format(Locale.ROOT, "%s (%.1f / %.1f)", dir, yaw, pitch));
    }
}
