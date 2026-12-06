package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import net.minecraft.client.MinecraftClient;

import java.util.List;

public final class BiomeModule extends HudModule {
    public BiomeModule() {
        super("Biome", "Shows the biome you are standing in (data already available to the client).");
        defaultPosition(4, 100);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return List.of();
        String name = mc.world.getBiome(mc.player.getBlockPos()).getKey()
                .map(k -> k.getValue().getPath())
                .orElse("unknown");
        StringBuilder sb = new StringBuilder();
        boolean up = true;
        for (char c : name.replace('_', ' ').toCharArray()) {
            sb.append(up ? Character.toUpperCase(c) : c);
            up = c == ' ';
        }
        return List.of("Biome: " + sb);
    }
}
