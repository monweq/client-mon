package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import dev.monclient.client.module.setting.BoolSetting;
import dev.monclient.client.module.setting.IntSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

public final class CoordinatesModule extends HudModule {
    private final IntSetting decimals = add(new IntSetting("Decimals", "Decimal places shown.", 1, 0, 3));
    private final BoolSetting otherDimension = add(new BoolSetting("Other Dimension", "Also show the Overworld/Nether equivalent (x8 / x1/8).", true));

    public CoordinatesModule() {
        super("Coordinates", "Shows your position.");
        defaultPosition(4, 20);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return List.of();
        String f = "%." + decimals.val() + "f";
        double x = mc.player.getX();
        double y = mc.player.getY();
        double z = mc.player.getZ();
        String main = String.format(Locale.ROOT, "XYZ: " + f + " / " + f + " / " + f, x, y, z);
        if (otherDimension.on()) {
            if (mc.world.getRegistryKey() == World.OVERWORLD) {
                return List.of(main, String.format(Locale.ROOT, "Nether: " + f + " / " + f, x / 8.0, z / 8.0));
            }
            if (mc.world.getRegistryKey() == World.NETHER) {
                return List.of(main, String.format(Locale.ROOT, "Overworld: " + f + " / " + f, x * 8.0, z * 8.0));
            }
        }
        return List.of(main);
    }
}
