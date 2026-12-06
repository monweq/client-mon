package dev.monclient.client.module.categories.hud;

import dev.monclient.client.core.MonClient;
import dev.monclient.client.hud.HudModule;
import dev.monclient.client.module.setting.BoolSetting;
import dev.monclient.client.module.setting.TextSetting;
import dev.monclient.client.util.ColorUtil;
import net.minecraft.client.MinecraftClient;

import java.util.List;

public final class WatermarkModule extends HudModule {
    private final TextSetting text = add(new TextSetting("Text", "Watermark text (click, type, Enter).", "MON CLIENT", 32));
    private final BoolSetting version = add(new BoolSetting("Show Version", "Append the mod version.", true));
    private final BoolSetting rainbow = add(new BoolSetting("Rainbow", "Animated rainbow text colour.", false));

    public WatermarkModule() {
        super("Watermark", "Customisable client watermark.");
        defaultPosition(4, 4);
        setShownInArrayList(false);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        String s = text.get();
        if (version.on()) s += " v" + MonClient.getVersion();
        return List.of(s);
    }

    @Override
    protected int lineColor(int index) {
        return rainbow.on() ? ColorUtil.rainbow(1f, 0f) : super.lineColor(index);
    }
}
