package org.example.keycount;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class VirtualKeyNamesTest {
    @Test
    public void namesWindowsSideSpecificModifierKeys() {
        assertEquals("Left Shift", VirtualKeyNames.nameFor(0xA0));
        assertEquals("Right Shift", VirtualKeyNames.nameFor(0xA1));
        assertEquals("Left Ctrl", VirtualKeyNames.nameFor(0xA2));
        assertEquals("Right Ctrl", VirtualKeyNames.nameFor(0xA3));
        assertEquals("Left Alt", VirtualKeyNames.nameFor(0xA4));
        assertEquals("Right Alt", VirtualKeyNames.nameFor(0xA5));
    }

    @Test
    public void namesWindowsKeys() {
        assertEquals("Left Windows", VirtualKeyNames.nameFor(0x5B));
        assertEquals("Right Windows", VirtualKeyNames.nameFor(0x5C));
        assertEquals("Menu", VirtualKeyNames.nameFor(0x5D));
    }
}
