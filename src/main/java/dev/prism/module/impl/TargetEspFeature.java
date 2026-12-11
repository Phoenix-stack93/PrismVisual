package dev.prism.module.impl;

import dev.prism.combat.TargetTracker;
import dev.prism.module.Category;
import dev.prism.module.Feature;
import dev.prism.setting.BoolSetting;
import dev.prism.setting.ColorSetting;
import dev.prism.setting.ModeSetting;
import dev.prism.setting.NumSetting;
import dev.prism.util.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.LivingEntity;

/**
 * Target ESP: после вашего удара вокруг цели появляется красивый маркер.
 * Рисуется частицами в мире, поэтому НЕ виден сквозь стены и ничего не раскрывает.
 */
public class TargetEspFeature extends Feature {
    public final ModeSetting mode = add(new ModeSetting("Mode", "Ring", "Ring", "Halo", "Orbit", "Spiral"));
    public final ColorSetting color = add(new ColorSetting("Color", 0xFF4D6D));
    public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
    public final NumSetting radius = add(new NumSetting("Radius", 1.0, 0.5, 2.5, 0.1));
    public final NumSetting speed = add(new NumSetting("Speed", 1.0, 0.3, 3.0, 0.1));
    public final NumSetting points = add(new NumSetting("Points", 12, 4, 24, 1));
    public final NumSetting showFor = add(new NumSetting("Show for (s)", 4.0, 1.0, 10.0, 0.5));

    private int tick;

    public TargetEspFeature() {
        super("Target ESP", "Marker around the entity you just hit (particle based)", Category.VISUALS, false);
        setDefaultEnabled(true);
    }

    @Override
    public void onTick(Minecraft mc) {
        ClientLevel level = mc.level;
        LivingEntity tg = TargetTracker.target();
        if (level == null || tg == null) return;
        if (!tg.isAlive() || tg.isRemoved()) {
            TargetTracker.clearTarget();
            return;
        }
        if (System.currentTimeMillis() - TargetTracker.hitTime() > showFor.get() * 1000) return;
        if (mc.player != null && mc.player.distanceTo(tg) > 48) return;

        tick++;
        double x = tg.getX(), y = tg.getY(), z = tg.getZ();
        double h = tg.getBbHeight();
        double r = (tg.getBbWidth() * 0.5 + 0.25) * radius.get();
        float sp = speed.f();
        int n = Math.max(2, points.i() / 3);

        int col = rainbow.get()
                ? Draw.hsv(System.currentTimeMillis() / 1000f * 0.4f, 0.75f, 1f) & 0xFFFFFF
                : color.get();
        DustParticleOptions dust = new DustParticleOptions(col, 0.7f);

        switch (mode.get()) {
            case "Ring" -> {
                double yy = y + h * (0.5 + 0.5 * Math.sin(tick * 0.12 * sp));
                for (int k = 0; k < n; k++) {
                    double a = tick * 0.35 * sp + k * Math.PI * 2 / n;
                    level.addParticle(dust, x + Math.cos(a) * r, yy, z + Math.sin(a) * r, 0, 0, 0);
                }
            }
            case "Halo" -> {
                for (int k = 0; k < n; k++) {
                    double a = tick * 0.3 * sp + k * Math.PI * 2 / n;
                    level.addParticle(dust, x + Math.cos(a) * r * 0.7, y + h + 0.3, z + Math.sin(a) * r * 0.7, 0, 0, 0);
                }
            }
            case "Orbit" -> {
                for (int k = 0; k < 3; k++) {
                    double a = tick * 0.25 * sp + k * Math.PI * 2 / 3;
                    double yy = y + h * 0.5 + Math.sin(tick * 0.1 * sp + k * 2) * h * 0.3;
                    level.addParticle(dust, x + Math.cos(a) * r, yy, z + Math.sin(a) * r, 0, 0, 0);
                }
            }
            case "Spiral" -> {
                double base = 0.5 + 0.5 * Math.sin(tick * 0.08 * sp);
                for (int strand = 0; strand < 2; strand++) {
                    double a = tick * 0.4 * sp + strand * Math.PI;
                    level.addParticle(dust, x + Math.cos(a) * r, y + h * base, z + Math.sin(a) * r, 0, 0, 0);
                }
            }
            default -> {
            }
        }
    }

    @Override
    public int previewHeight() {
        return 84;
    }

    @Override
    public void drawPreview(GuiGraphics g, int x, int y, int w, int h, float fade) {
        Draw.rrect(g, x, y, w, h, 6, Draw.alpha(0xFF0A0B0F, fade));
        int cx = x + w / 2, base = y + h - 12;
        Draw.rrect(g, cx - 6, base - 34, 12, 34, 3, Draw.alpha(0xFF2A2D3A, fade));
        Draw.rrect(g, cx - 5, base - 45, 10, 10, 2, Draw.alpha(0xFF2A2D3A, fade));
        double t = (System.currentTimeMillis() % 100000L) / 1000.0;
        float sp = speed.f(), rad = radius.f();
        int pts = points.i();
        int n = mode.is("Orbit") ? 3 : pts;
        for (int k = 0; k < n; k++) {
            double a, px, py;
            switch (mode.get()) {
                case "Halo" -> {
                    a = t * 2.0 * sp + k * Math.PI * 2 / n;
                    px = cx + Math.cos(a) * 11 * rad;
                    py = base - 50 + Math.sin(a) * 3.5 * rad;
                }
                case "Orbit" -> {
                    a = t * 1.8 * sp + k * Math.PI * 2 / n;
                    px = cx + Math.cos(a) * 17 * rad;
                    py = base - 24 + Math.sin(t * 1.2 * sp + k * 2) * 12 + Math.sin(a) * 4 * rad;
                }
                case "Spiral" -> {
                    a = t * 2.4 * sp + (k % 2) * Math.PI;
                    double lift = (k * 1.0 / n) * 0.0;
                    px = cx + Math.cos(a) * 14 * rad;
                    py = base - 40 * (0.5 + 0.5 * Math.sin(t * 0.9 * sp + k * 0.12)) + Math.sin(a) * 4 * rad - lift;
                }
                default -> {
                    a = t * 2.0 * sp + k * Math.PI * 2 / n;
                    px = cx + Math.cos(a) * 15 * rad;
                    py = base - 38 * (0.5 + 0.5 * Math.sin(t * 1.4 * sp)) + Math.sin(a) * 5 * rad;
                }
            }
            float depth = (float) ((Math.sin(a) + 1) / 2);
            int col = rainbow.get() ? Draw.hsv((float) (t * 0.4 + k * 0.04), 0.75f, 1f) : color.argb();
            Draw.glowDot(g, (float) px, (float) py, 1.2f + depth * 1.4f, col, fade * (0.3f + 0.7f * depth));
        }
    }
}
