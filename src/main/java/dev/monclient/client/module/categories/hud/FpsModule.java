package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import net.minecraft.client.MinecraftClient;

import java.util.List;

public final class FpsModule extends HudModule {
    public FpsModule() {
        super("FPS", "Shows frames per second.");
        defaultPosition(4, 44);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        return List.of(mc.getCurrentFps() + " FPS");
    }
}
