package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import net.minecraft.client.MinecraftClient;

import java.util.List;

/** Time since the module was enabled or since the last world join. */
public final class SessionTimerModule extends HudModule {
    private long startMs = System.currentTimeMillis();

    public SessionTimerModule() {
        super("Session Timer", "Shows how long you have been playing this session.");
        defaultPosition(4, 128);
    }

    @Override
    protected void onEnable() {
        startMs = System.currentTimeMillis();
    }

    @Override
    public void onWorldLeave() {
        startMs = System.currentTimeMillis();
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        long s = (System.currentTimeMillis() - startMs) / 1000L;
        return List.of(String.format("Session: %02d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60));
    }
}
