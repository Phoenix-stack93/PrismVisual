package dev.prism.util;

import dev.prism.module.ModuleManager;
import dev.prism.module.impl.InterfaceFeature;

/** Цвета интерфейса, берутся из модуля Interface. */
public final class Theme {
    private Theme() {
    }

    // bg, panel, card, cardHover
    private static final int[][] PALETTES = {
            {0xFF0E0F14, 0xFF14151C, 0xFF1C1E27, 0xFF252833}, // Midnight
            {0xFF111111, 0xFF181818, 0xFF212121, 0xFF2B2B2B}, // Graphite
            {0xFF0F0B16, 0xFF16101F, 0xFF201830, 0xFF2B2140}, // Obsidian
            {0xFF081316, 0xFF0D1B1F, 0xFF132A30, 0xFF1B3841}  // Ocean
    };

    private static int[] pal() {
        InterfaceFeature i = ModuleManager.INTERFACE;
        return PALETTES[i == null ? 0 : i.theme.index()];
    }

    public static int bg() {
        return pal()[0];
    }

    public static int panel() {
        return pal()[1];
    }

    public static int card() {
        return pal()[2];
    }

    public static int cardHover() {
        return pal()[3];
    }

    public static int text() {
        return 0xFFE8E8F0;
    }

    public static int textDim() {
        return 0xFF8A8D9C;
    }

    public static float opacity() {
        InterfaceFeature i = ModuleManager.INTERFACE;
        return i == null ? 0.92f : i.opacity.f();
    }

    public static float guiScale() {
        InterfaceFeature i = ModuleManager.INTERFACE;
        return i == null ? 1f : i.guiScale.f();
    }

    /** Акцентный цвет; offset сдвигает оттенок в режиме радуги. */
    public static int accent(float offset) {
        InterfaceFeature i = ModuleManager.INTERFACE;
        if (i == null) return 0xFF7C5CFF;
        if (i.rainbow.get()) {
            float t = (System.currentTimeMillis() % 100000L) / 1000f;
            return Draw.hsv(t * i.rainbowSpeed.f() + offset, 0.7f, 1f);
        }
        return i.accent.argb();
    }
}
