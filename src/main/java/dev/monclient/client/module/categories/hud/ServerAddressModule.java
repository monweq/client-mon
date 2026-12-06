package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import dev.monclient.client.module.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

import java.util.List;

public final class ServerAddressModule extends HudModule {
    private final BoolSetting hide = add(new BoolSetting("Hide Address", "Show a placeholder instead of the address (useful when streaming).", false));

    public ServerAddressModule() {
        super("Server Address", "Shows the server you are connected to.");
        defaultPosition(4, 142);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        if (mc.isInSingleplayer()) return List.of("Singleplayer");
        ServerInfo info = mc.getCurrentServerEntry();
        if (info == null) return List.of("Not connected");
        return List.of(hide.on() ? "Server: hidden" : info.address);
    }
}
