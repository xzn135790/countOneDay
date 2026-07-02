package org.example.keycount;

import java.awt.event.KeyEvent;

public final class VirtualKeyNames {
    private VirtualKeyNames() {
    }

    public static String nameFor(int virtualKeyCode) {
        String windowsName = windowsSpecificNameFor(virtualKeyCode);
        if (windowsName != null) {
            return windowsName;
        }

        String text = KeyEvent.getKeyText(virtualKeyCode);
        if (text == null || text.trim().length() == 0 || text.startsWith("Unknown")) {
            return "VK_" + virtualKeyCode;
        }
        return text;
    }

    private static String windowsSpecificNameFor(int virtualKeyCode) {
        switch (virtualKeyCode) {
            case 0x5B:
                return "Left Windows";
            case 0x5C:
                return "Right Windows";
            case 0x5D:
                return "Menu";
            case 0xA0:
                return "Left Shift";
            case 0xA1:
                return "Right Shift";
            case 0xA2:
                return "Left Ctrl";
            case 0xA3:
                return "Right Ctrl";
            case 0xA4:
                return "Left Alt";
            case 0xA5:
                return "Right Alt";
            default:
                return null;
        }
    }
}
