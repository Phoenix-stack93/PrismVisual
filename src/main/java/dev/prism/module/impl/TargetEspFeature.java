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
}
