package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import dev.monclient.client.module.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;

import java.util.List;
import java.util.Locale;

/** Movement speed in blocks per second, measured from the position delta of each tick. */
public final class SpeedModule extends HudModule {
    private final BoolSetting vertical = add(new BoolSetting("Include Vertical", "Include vertical movement in the speed.", false));

    private double lastX;
    private double lastY;
    private double lastZ;
    private boolean hasLast;
    private double speed;

    public SpeedModule() {
        super("Speed", "Shows your movement speed in blocks per second.");
        defaultPosition(4, 114);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) return;
        double x = mc.player.getX();
        double y = mc.player.getY();
        double z = mc.player.getZ();
        if (hasLast) {
            double dx = x - lastX;
            double dz = z - lastZ;
            double dy = vertical.on() ? y - lastY : 0;
            speed = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
        }
        lastX = x;
        lastY = y;
        lastZ = z;
        hasLast = true;
    }

    @Override
    public void onWorldLeave() {
        hasLast = false;
        speed = 0;
    }

    @Override
    protected void onDisable() {
        hasLast = false;
        speed = 0;
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        return List.of(String.format(Locale.ROOT, "Speed: %.2f b/s", speed));
    }
}
