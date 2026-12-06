package dev.monclient.client.module.categories.client;

import dev.monclient.client.gui.ClickGuiScreen;
import dev.monclient.client.module.Category;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.setting.BoolSetting;
import dev.monclient.client.module.setting.ColorSetting;
import dev.monclient.client.module.setting.DoubleSetting;
import dev.monclient.client.module.setting.EnumSetting;
import dev.monclient.client.module.setting.IntSetting;
import dev.monclient.client.theme.Theme;
import dev.monclient.client.theme.ThemePreset;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/** The ClickGUI entry: owns the GUI appearance settings and opens the screen with its keybind (Right Shift). */
public final class ClickGuiModule extends Module {
    public static ClickGuiModule INSTANCE;

    public final EnumSetting<ThemePreset> preset = add(new EnumSetting<>("Theme", "Colour preset. Choose Custom to use the colours below.", ThemePreset.MIDNIGHT));
    public final EnumSetting<Theme.ColorMode> colorMode = add(new EnumSetting<>("Color Mode", "Static accent, animated rainbow, or animated gradient.", Theme.ColorMode.STATIC));
    public final ColorSetting customAccent = add(new ColorSetting("Custom Accent", "Accent colour for the Custom theme (#RRGGBB).", 0xFF5B8CFF));
    public final ColorSetting customAccent2 = add(new ColorSetting("Custom Accent 2", "Second colour for gradients in the Custom theme.", 0xFF9B6BFF));
    public final ColorSetting customBackground = add(new ColorSetting("Custom Background", "Panel colour for the Custom theme.", 0xFF101010));
    public final IntSetting opacity = add(new IntSetting("Opacity", "Panel opacity in percent.", 90, 20, 100));
    public final DoubleSetting animationSpeed = add(new DoubleSetting("Animation Speed", "Speed of GUI animations.", 1.0, 0.25, 3.0, 0.05));
    public final IntSetting cornerRadius = add(new IntSetting("Corner Radius", "Rounded corner radius in pixels.", 4, 0, 8));
    public final BoolSetting shadow = add(new BoolSetting("Shadow", "Draw soft shadows behind panels.", true));
    public final BoolSetting tooltips = add(new BoolSetting("Tooltips", "Show a description when hovering a module or setting.", true));

    public ClickGuiModule() {
        super("ClickGUI", "Opens the module menu. Left-click toggles, right-click expands settings, middle-click binds a key.", Category.CLIENT);
        INSTANCE = this;
        defaultKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    @Override
    public boolean isToggleable() {
        return false;
    }

    @Override
    public void onKeyPressed() {
        MinecraftClient.getInstance().setScreen(new ClickGuiScreen());
    }

    @Override
    public void onGuiClick() {
        // The GUI is already open; clicking the module name does nothing.
    }
}
