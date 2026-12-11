package dev.prism.module.impl;

import dev.prism.module.HudFeature;
import dev.prism.module.Feature;
import dev.prism.module.ModuleManager;
import dev.prism.setting.BoolSetting;
import dev.prism.setting.ModeSetting;
import dev.prism.util.Draw;
import dev.prism.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Список активных модулей. */
public class ModuleListFeature extends HudFeature {
    public final ModeSetting side = add(new ModeSetting("Side", "Right", "Right", "Left"));
    public final BoolSetting background = add(new BoolSetting("Background", true));

    private final List<Feature> active = new ArrayList<>();
    private int builtVersion = -1;
    private int builtFontNameCount = -1;

    public ModuleListFeature() {
        super("Module List", "Shows the list of enabled modules", 0, 4);
        setDefaultEnabled(true);
    }

    @Override
    public void render(GuiGraphics g, Minecraft mc) {
        if (builtVersion != ModuleManager.version || builtFontNameCount != ModuleManager.ALL.size()) {
            builtVersion = ModuleManager.version;
            builtFontNameCount = ModuleManager.ALL.size();
            active.clear();
            for (int i = 0; i < ModuleManager.ALL.size(); i++) {
                Feature f = ModuleManager.ALL.get(i);
                if (f.isEnabled() && !f.alwaysOn && f != this) active.add(f);
            }
            active.sort((a, b) -> Integer.compare(mc.font.width(b.name), mc.font.width(a.name)));
        }
        boolean right = side.is("Right");
        int sw = g.guiWidth();
        int yy = 4;
        for (int i = 0; i < active.size(); i++) {
            Feature f = active.get(i);
            int tw = mc.font.width(f.name);
            int bw = tw + 10;
            int bx = right ? sw - bw - 4 : 4;
            if (background.get()) {
                Draw.rrect(g, bx, yy, bw, 12, 3, Draw.alpha(Theme.card(), Theme.opacity()));
            }
            int col = Theme.accent(i * 0.06f);
            if (right) g.fill(bx + bw - 2, yy + 2, bx + bw - 1, yy + 10, col);
            else g.fill(bx + 1, yy + 2, bx + 2, yy + 10, col);
            g.drawString(mc.font, f.name, right ? bx + 4 : bx + 6, yy + 2, col, true);
            yy += 13;
        }
    }
}
