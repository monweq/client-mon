package dev.monclient.client.core;

import dev.monclient.client.command.MonCommand;
import dev.monclient.client.config.ConfigManager;
import dev.monclient.client.hud.HudRenderer;
import dev.monclient.client.hud.NotificationManager;
import dev.monclient.client.keybind.KeybindManager;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.ModuleManager;
import dev.monclient.client.scan.ScanService;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/** Client entrypoint: wires the framework to Fabric events. */
public final class MonClient implements ClientModInitializer {
    public static final String MOD_ID = "monclient";
    public static final String NAME = "MON CLIENT";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    private static Supplier<Screen> pendingScreen;

    @Override
    public void onInitializeClient() {
        LOGGER.info("Initialising {} {}", NAME, getVersion());

        ModuleManager.INSTANCE.init();
        ConfigManager.init();

        Module.setToggleListener(module -> {
            NotificationManager.push(module.getName() + (module.isEnabled() ? " enabled" : " disabled"));
            ConfigManager.markDirty();
        });

        ClientTickEvents.END_CLIENT_TICK.register(MonClient::onTick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigManager.saveNow());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ModuleManager.INSTANCE.onWorldLeave());
        HudRenderCallback.EVENT.register((context, tickCounter) -> HudRenderer.render(context));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> MonCommand.register(dispatcher));
    }

    private static void onTick(MinecraftClient mc) {
        try {
            if (pendingScreen != null && mc.currentScreen == null) {
                Supplier<Screen> s = pendingScreen;
                pendingScreen = null;
                mc.setScreen(s.get());
            }
            KeybindManager.tick(mc);
            ModuleManager.INSTANCE.tick(mc);
            ScanService.INSTANCE.tick(mc);
            ConfigManager.tick();
        } catch (Throwable t) {
            LOGGER.error("Unexpected error in client tick", t);
        }
    }

    /** Opens a screen on the next tick (needed when called from a chat command). */
    public static void openScreenNextTick(Supplier<Screen> screen) {
        pendingScreen = screen;
    }

    public static void markConfigDirty() {
        ConfigManager.markDirty();
    }

    public static void notify(String text) {
        NotificationManager.push(text);
    }

    public static String getVersion() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("dev");
    }
}
