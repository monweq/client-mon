package dev.monclient.client.module.setting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonPrimitive;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class SettingsTest {
    enum Mode { A, B, C }

    @Test
    void intSettingClamps() {
        IntSetting s = new IntSetting("n", "d", 5, 0, 10);
        s.set(99);
        assertEquals(10, s.val());
        s.set(-4);
        assertEquals(0, s.val());
    }

    @Test
    void doubleSettingSnapsToStep() {
        DoubleSetting s = new DoubleSetting("n", "d", 1.0, 0.0, 2.0, 0.25);
        s.set(0.6);
        assertEquals(0.5, s.val(), 1e-9);
        s.set(Double.NaN);
        assertEquals(0.5, s.val(), 1e-9);
    }

    @Test
    void enumCyclesBothWays() {
        EnumSetting<Mode> s = new EnumSetting<>("n", "d", Mode.A);
        s.cycle(true);
        assertEquals(Mode.B, s.get());
        s.cycle(false);
        s.cycle(false);
        assertEquals(Mode.C, s.get());
    }

    @Test
    void enumDeserializeIgnoresUnknownNames() {
        EnumSetting<Mode> s = new EnumSetting<>("n", "d", Mode.A);
        s.deserialize(new JsonPrimitive("nope"));
        assertEquals(Mode.A, s.get());
        s.deserialize(new JsonPrimitive("c"));
        assertEquals(Mode.C, s.get());
    }

    @Test
    void colorSerializesAsHex() {
        ColorSetting s = new ColorSetting("n", "d", 0xFF112233);
        assertEquals("#FF112233", s.serialize().getAsString());
        s.deserialize(new JsonPrimitive("#80ABCDEF"));
        assertEquals(0x80ABCDEF, s.argb());
    }

    @Test
    void invalidJsonKeepsValue() {
        BoolSetting b = new BoolSetting("n", "d", true);
        b.deserialize(new JsonPrimitive("yes"));
        assertTrue(b.on());
        IntSetting i = new IntSetting("n", "d", 3, 0, 5);
        i.deserialize(new JsonPrimitive("oops"));
        assertEquals(3, i.val());
    }

    @Test
    void textSettingTruncates() {
        TextSetting t = new TextSetting("n", "d", "x", 4);
        t.set("abcdefgh");
        assertEquals("abcd", t.get());
    }

    @Test
    void changeListenerFiresOnlyOnRealChanges() {
        AtomicInteger calls = new AtomicInteger();
        Setting.setChangeListener(calls::incrementAndGet);
        try {
            BoolSetting b = new BoolSetting("n", "d", false);
            b.set(false);
            assertEquals(0, calls.get());
            b.toggle();
            assertEquals(1, calls.get());
            assertTrue(b.on());
            b.reset();
            assertFalse(b.on());
        } finally {
            Setting.setChangeListener(null);
        }
    }
}
