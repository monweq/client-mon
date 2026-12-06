package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import dev.monclient.client.module.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ClockModule extends HudModule {
    private static final DateTimeFormatter H24 = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter H24S = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter H12 = DateTimeFormatter.ofPattern("hh:mm a");
    private static final DateTimeFormatter H12S = DateTimeFormatter.ofPattern("hh:mm:ss a");

    private final BoolSetting twentyFour = add(new BoolSetting("24 Hour", "Use 24-hour time.", true));
    private final BoolSetting seconds = add(new BoolSetting("Seconds", "Show seconds.", false));

    public ClockModule() {
        super("Clock", "Shows your real-world local time.");
        defaultPosition(4, 72);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        DateTimeFormatter f = twentyFour.on() ? (seconds.on() ? H24S : H24) : (seconds.on() ? H12S : H12);
        return List.of(LocalTime.now().format(f));
    }
}
