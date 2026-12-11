package dev.prism.module.impl;

import dev.prism.module.HudFeature;
import dev.prism.setting.NumSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class CoordsFeature extends HudFeature {
    public final NumSetting decimals = add(new NumSetting("Decimals", 1, 0, 3, 1));

    private int lastX = Integer.MIN_VALUE, lastY, lastZ, lastDec = -1;
    private String cached = "";

    public CoordsFeature() {
        super("Coordinates", "Shows your XYZ position", 4, 20);
    }

    @Override
    public void render(GuiGraphics g, Minecraft mc) {
        if (mc.player == null) return;
        int dec = decimals.i();
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        int scale = (int) Math.pow(10, dec);
        int ix = (int) Math.floor(px * scale), iy = (int) Math.floor(py * scale), iz = (int) Math.floor(pz * scale);
        if (ix != lastX || iy != lastY || iz != lastZ || dec != lastDec) {
            lastX = ix;
            lastY = iy;
            lastZ = iz;
            lastDec = dec;
            String f = "%." + dec + "f";
            cached = String.format(java.util.Locale.ROOT, "XYZ: " + f + " " + f + " " + f, px, py, pz);
        }
        pill(g, mc, cached);
    }
}
