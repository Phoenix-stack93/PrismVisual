package dev.prism.module.impl;

import dev.prism.module.Category;
import dev.prism.module.Feature;
import dev.prism.setting.BoolSetting;
import dev.prism.setting.ColorSetting;
import dev.prism.setting.ModeSetting;
import dev.prism.setting.NumSetting;

/** Оформление всего интерфейса мода. */
public class InterfaceFeature extends Feature {
    public final ModeSetting theme = add(new ModeSetting("Theme", "Midnight", "Midnight", "Graphite", "Obsidian", "Ocean"));
    public final ColorSetting accent = add(new ColorSetting("Accent color", 0x7C5CFF));
    public final BoolSetting rainbow = add(new BoolSetting("Rainbow accent", false));
    public final NumSetting rainbowSpeed = add(new NumSetting("Rainbow speed", 0.25, 0.05, 1.0, 0.05));
    public final NumSetting opacity = add(new NumSetting("Opacity", 0.92, 0.3, 1.0, 0.01));
    public final NumSetting guiScale = add(new NumSetting("Menu scale", 1.0, 0.6, 1.6, 0.05));

    public InterfaceFeature() {
        super("Interface", "Menu theme, accent color, rainbow, opacity and scale", Category.SETTINGS, true);
    }
}
