package dev.prism.module.impl;

import dev.prism.module.HudFeature;
import dev.prism.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class FpsFeature extends HudFeature {
    public final BoolSetting label = add(new BoolSetting("Show label", true));

    private int frames;
    private long windowStart = System.currentTimeMillis();
    private int fps;
    private String cached = "FPS: 0";
    private int cachedFps = -1;

    public FpsFeature() {
        super("FPS Counter", "Shows current frames per second", 4, 4);
    }

    @Override
    public void render(GuiGraphics g, Minecraft mc) {
        frames++;
        long now = System.currentTimeMillis();
        if (now - windowStart >= 500) {
            fps = (int) (frames * 1000L / (now - windowStart));
            frames = 0;
            windowStart = now;
        }
        if (fps != cachedFps) {
            cachedFps = fps;
            cached = label.get() ? "FPS: " + fps : Integer.toString(fps);
        }
        pill(g, mc, cached);
    }
}
