package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import dev.monclient.client.module.Category;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.ModuleManager;
import dev.monclient.client.module.setting.BoolSetting;
import dev.monclient.client.theme.Theme;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

/** Lists every enabled module (sorted by width). Modules opt out with the "Show in ArrayList" toggle. */
public final class ArrayListModule extends HudModule {
    private final BoolSetting accentColors = add(new BoolSetting("Theme Colors", "Colour entries with the GUI accent colour.", true));
    private final BoolSetting showHud = add(new BoolSetting("Include HUD Modules", "Also list HUD widgets.", false));

    public ArrayListModule() {
        super("ArrayList", "Shows all enabled modules.");
        defaultPosition(-4, 4);
        setShownInArrayList(false);
    }

    @Override
    protected boolean alignRight() { return true; }

    @Override
    protected int lineColor(int index) {
        return accentColors.on() ? Theme.accent(index * 0.07f) : super.lineColor(index);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        List<String> out = new ArrayList<>();
        for (Module m : ModuleManager.INSTANCE.all()) {
            if (!m.isEnabled() || !m.isShownInArrayList() || m == this) continue;
            if (m.getCategory() == Category.CLIENT) continue;
            if (m.getCategory() == Category.HUD && !showHud.on()) continue;
            String info = m.getArrayListInfo();
            out.add(info == null ? m.getName() : m.getName() + " [" + info + "]");
        }
        out.sort((a, b) -> Integer.compare(mc.textRenderer.getWidth(b), mc.textRenderer.getWidth(a)));
        return out;
    }
}
