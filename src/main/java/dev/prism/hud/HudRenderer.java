package dev.prism.hud;

import dev.prism.module.Feature;
import dev.prism.module.HudFeature;
import dev.prism.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class HudRenderer {
    private HudRenderer() {
    }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        for (int i = 0; i < ModuleManager.ALL.size(); i++) {
            Feature f = ModuleManager.ALL.get(i);
            if (!f.isEnabled()) continue;
            f.overlay(g, mc);
            if (f instanceof HudFeature h) h.render(g, mc);
        }
    }
}
