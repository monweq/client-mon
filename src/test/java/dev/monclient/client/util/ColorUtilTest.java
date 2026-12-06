package dev.monclient.client.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ColorUtilTest {
    @Test
    void parsesSixDigitHexAsOpaque() {
        assertEquals(0xFF112233, ColorUtil.parseHex("#112233"));
        assertEquals(0xFF112233, ColorUtil.parseHex("112233"));
    }

    @Test
    void parsesEightDigitHexWithAlpha() {
        assertEquals(0x80FF0000, ColorUtil.parseHex("#80FF0000"));
    }

    @Test
    void rejectsInvalidHex() {
        assertNull(ColorUtil.parseHex("#12"));
        assertNull(ColorUtil.parseHex("zzzzzz"));
        assertNull(ColorUtil.parseHex(null));
    }

    @Test
    void roundTripsThroughHex() {
        assertEquals(0xFF5B8CFF, ColorUtil.parseHex(ColorUtil.toHex(0xFF5B8CFF)));
    }

    @Test
    void hsvPrimaries() {
        assertEquals(0xFFFF0000, ColorUtil.hsv(0f, 1f, 1f));
        assertEquals(0xFF00FF00, ColorUtil.hsv(1f / 3f, 1f, 1f));
        assertEquals(0xFF0000FF, ColorUtil.hsv(2f / 3f, 1f, 1f));
    }

    @Test
    void lerpEndpoints() {
        assertEquals(0xFF000000, ColorUtil.lerp(0xFF000000, 0xFFFFFFFF, 0f));
        assertEquals(0xFFFFFFFF, ColorUtil.lerp(0xFF000000, 0xFFFFFFFF, 1f));
    }
}
