package dev.monclient.client.module.categories.movement;

import dev.monclient.client.module.Category;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Keeps you sprinting while you hold the forward key, like the vanilla "Toggle Sprint" accessibility
 * option. Does not change movement speed beyond what vanilla sprinting provides.
 */
public final class ToggleSprintModule extends Module {
    private final BoolSetting sneakCancels = add(new BoolSetting("Sneak Cancels", "Stop sprinting while sneaking.", true));

    public ToggleSprintModule() {
        super("Toggle Sprint", "Automatically sprint while holding the forward key.", Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.currentScreen != null) return;
        if (!mc.options.forwardKey.isPressed()) return;
        if (sneakCancels.on() && p.isSneaking()) return;
        if (p.getHungerManager().getFoodLevel() <= 6 && !p.getAbilities().allowFlying) return;
        if (p.isUsingItem() || p.horizontalCollision) return;
        p.setSprinting(true);
    }

    @Override
    public String getArrayListInfo() {
        return "Auto";
    }
}
