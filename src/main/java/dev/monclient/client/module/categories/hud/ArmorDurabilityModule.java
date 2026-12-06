package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import dev.monclient.client.module.setting.IntSetting;
import dev.monclient.client.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Durability of worn armor, coloured green to red, with a warning threshold. */
public final class ArmorDurabilityModule extends HudModule {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final IntSetting warnPercent = add(new IntSetting("Warn Below %", "Pieces below this durability are shown in red.", 15, 1, 100));
    private final int[] percents = new int[SLOTS.length];

    public ArmorDurabilityModule() {
        super("Armor Durability", "Shows the durability of your armor pieces.");
        defaultPosition(-4, -70);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        List<String> out = new ArrayList<>(4);
        java.util.Arrays.fill(percents, -1);
        if (mc.player == null) return out;
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = mc.player.getEquippedStack(SLOTS[i]);
            if (stack.isEmpty() || !stack.isDamageable()) continue;
            int max = stack.getMaxDamage();
            int left = max - stack.getDamage();
            int pct = Math.round(100f * left / Math.max(1, max));
            percents[out.size()] = pct;
            out.add(stack.getName().getString() + " " + left + "/" + max + " (" + pct + "%)");
        }
        if (out.isEmpty()) out.add("No armor");
        return out;
    }

    @Override
    protected boolean alignRight() { return true; }

    @Override
    protected int lineColor(int index) {
        int pct = index < percents.length ? percents[index] : -1;
        if (pct < 0) return super.lineColor(index);
        if (pct <= warnPercent.val()) return 0xFFFF4444;
        return ColorUtil.lerp(0xFFFFC94D, 0xFF55FF77, Math.min(1f, pct / 100f));
    }
}
