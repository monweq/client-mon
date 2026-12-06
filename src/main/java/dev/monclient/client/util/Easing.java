package dev.monclient.client.util;

/** Easing and smoothing helpers used by the GUI animations. */
public final class Easing {
    private Easing() {}

    public static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static float easeOutCubic(float t) {
        float u = 1f - clamp01(t);
        return 1f - u * u * u;
    }

    public static float easeInOutQuad(float t) {
        t = clamp01(t);
        return t < 0.5f ? 2f * t * t : 1f - (float) Math.pow(-2f * t + 2f, 2) / 2f;
    }

    /**
     * Frame-rate independent exponential smoothing. Moves {@code current} towards {@code target}.
     *
     * @param dt    seconds since last frame
     * @param speed larger is faster (roughly 1/seconds)
     */
    public static float smooth(float current, float target, float dt, float speed) {
        float next = current + (target - current) * (1f - (float) Math.exp(-speed * dt));
        return Math.abs(target - next) < 0.001f ? target : next;
    }
}
