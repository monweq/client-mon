package dev.monclient.client.module.categories.hud;

import dev.monclient.client.hud.HudModule;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Clicks per second. Polls the mouse buttons every rendered frame (not per tick) so fast clicking
 * is counted accurately. Only counts clicks made with no screen open.
 */
public final class CpsModule extends HudModule {
    private final ArrayDeque<Long> left = new ArrayDeque<>();
    private final ArrayDeque<Long> right = new ArrayDeque<>();
    private boolean leftDown;
    private boolean rightDown;

    public CpsModule() {
        super("CPS", "Shows left/right clicks per second.");
        defaultPosition(4, 156);
    }

    @Override
    protected List<String> lines(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        long handle = mc.getWindow().getHandle();
        boolean canCount = mc.currentScreen == null;

        boolean l = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (canCount && l && !leftDown) left.addLast(now);
        if (canCount && r && !rightDown) right.addLast(now);
        leftDown = l;
        rightDown = r;

        while (!left.isEmpty() && now - left.peekFirst() > 1000) left.removeFirst();
        while (!right.isEmpty() && now - right.peekFirst() > 1000) right.removeFirst();
        return List.of("CPS: " + left.size() + " | " + right.size());
    }

    @Override
    protected void onDisable() {
        left.clear();
        right.clear();
    }
}
