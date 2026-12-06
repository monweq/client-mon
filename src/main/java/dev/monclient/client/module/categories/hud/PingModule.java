package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;

import java.util.List;

public final class PingModule extends HudModule {
    public PingModule() {
        super("Ping", "Shows your latency to the server (as reported by the player list).");
        defaultPosition(4, 58);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        if (mc.player == null || mc.getNetworkHandler() == null) return List.of("Ping: N/A");
        if (mc.isInSingleplayer()) return List.of("Ping: local");
        PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return List.of(entry == null ? "Ping: N/A" : "Ping: " + entry.getLatency() + " ms");
    }
}
