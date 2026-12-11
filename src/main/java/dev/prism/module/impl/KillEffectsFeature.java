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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** Красивые эффекты, когда вы убиваете сущность. Только визуально (клиентские частицы). */
public class KillEffectsFeature extends Feature {
    public final ModeSetting mode = add(new ModeSetting("Mode", "Burst", "Burst", "Ring", "Lightning", "Soul", "Fireworks", "Spiral"));
    public final ColorSetting color = add(new ColorSetting("Color", 0x7C5CFF));
    public final BoolSetting rainbow = add(new BoolSetting("Rainbow", false));
    public final NumSetting amount = add(new NumSetting("Amount", 60, 10, 200, 5));
    public final NumSetting duration = add(new NumSetting("Duration (s)", 1.0, 0.3, 3.0, 0.1));
    public final NumSetting size = add(new NumSetting("Size", 1.2, 0.5, 3.0, 0.1));
    public final BoolSetting flash = add(new BoolSetting("Screen flash", false));
    public final NumSetting flashStrength = add(new NumSetting("Flash strength", 0.35, 0.1, 0.8, 0.05));

    private static final int MAX = 6;
    private final double[] fx = new double[MAX], fy = new double[MAX], fz = new double[MAX], fh = new double[MAX];
    private final int[] age = new int[MAX], dur = new int[MAX];
    private final boolean[] on = new boolean[MAX];
    private int next = 0;
    private long flashStart = 0;

    public KillEffectsFeature() {
        super("Kill Effects", "Particle effects when you kill an entity", Category.COMBAT, false);
        setDefaultEnabled(true);
    }

    @Override
    public void onTick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null) return;

        long now = System.currentTimeMillis();
        List<TargetTracker.Tracked> list = TargetTracker.list();
        for (int i = list.size() - 1; i >= 0; i--) {
            TargetTracker.Tracked t = list.get(i);
            LivingEntity e = t.entity;
            if (now - t.time > 8000) {
                list.remove(i);
            } else if (e.isDeadOrDying()) {
                trigger(e);
                list.remove(i);
            } else if (e.isRemoved()) {
                list.remove(i);
            }
        }

        for (int i = 0; i < MAX; i++) {
            if (!on[i]) continue;
            step(level, i);
            age[i]++;
            if (age[i] >= dur[i]) on[i] = false;
        }
    }

    private void trigger(LivingEntity e) {
        int slot = -1;
        for (int i = 0; i < MAX; i++) if (!on[i]) { slot = i; break; }
        if (slot < 0) {
            slot = next;
            next = (next + 1) % MAX;
        }
        fx[slot] = e.getX();
        fy[slot] = e.getY();
        fz[slot] = e.getZ();
        fh[slot] = Math.max(0.5, e.getBbHeight());
        age[slot] = 0;
        dur[slot] = Math.max(6, (int) (duration.get() * 20));
        on[slot] = true;
        if (flash.get()) flashStart = System.currentTimeMillis();
    }

    private int colorAt(float offset) {
        if (rainbow.get()) return Draw.hsv(System.currentTimeMillis() / 1000f * 0.4f + offset, 0.75f, 1f) & 0xFFFFFF;
        return color.get();
    }

    private void step(ClientLevel level, int i) {
        float t = age[i] / (float) dur[i];
        float ease = 1f - (1f - t) * (1f - t);
        float sz = size.f();
        double x = fx[i], y = fy[i], z = fz[i], h = fh[i];
        var rnd = level.random;
        int per = Math.max(2, (int) Math.ceil(amount.get() / (double) dur[i] * 1.6));
        per = Math.min(per, 40);
        DustParticleOptions dust = new DustParticleOptions(colorAt(t), 0.9f);

        switch (mode.get()) {
            case "Burst" -> {
                double r = sz * (0.2 + 0.9 * ease);
                for (int k = 0; k < per; k++) {
                    double th = rnd.nextDouble() * Math.PI * 2, zz = rnd.nextDouble() * 2 - 1, s = Math.sqrt(1 - zz * zz);
                    level.addParticle(dust, x + r * s * Math.cos(th), y + h / 2 + r * zz, z + r * s * Math.sin(th), 0, 0, 0);
                }
                if (age[i] < 3) {
                    for (int k = 0; k < 8; k++) {
                        double th = rnd.nextDouble() * Math.PI * 2;
                        level.addParticle(ParticleTypes.END_ROD, x, y + h / 2, z,
                                Math.cos(th) * 0.12 * sz, (rnd.nextDouble() - 0.3) * 0.15, Math.sin(th) * 0.12 * sz);
                    }
                }
            }
            case "Ring" -> {
                double r = sz * (0.3 + 0.9 * ease);
                int n = Math.min(40, Math.max(10, per * 2));
                double off = rnd.nextDouble() * Math.PI * 2;
                for (int k = 0; k < n; k++) {
                    double a = off + k * Math.PI * 2 / n;
                    level.addParticle(dust, x + Math.cos(a) * r, y + 0.1 + h * 0.6 * t, z + Math.sin(a) * r, 0, 0, 0);
                }
            }
            case "Lightning" -> {
                if (age[i] <= 5) {
                    double cx = x, cz = z;
                    for (double yy = y; yy < y + 7; yy += 0.4) {
                        cx += (rnd.nextDouble() - 0.5) * 0.5;
                        cz += (rnd.nextDouble() - 0.5) * 0.5;
                        level.addParticle(ParticleTypes.ELECTRIC_SPARK, cx, yy, cz, 0, 0, 0);
                        if (rnd.nextInt(2) == 0) level.addParticle(dust, cx, yy, cz, 0, 0, 0);
                    }
                    for (int k = 0; k < 6; k++) {
                        double a = rnd.nextDouble() * Math.PI * 2;
                        level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + Math.cos(a) * 0.6, y + 0.1, z + Math.sin(a) * 0.6,
                                Math.cos(a) * 0.15, 0.05, Math.sin(a) * 0.15);
                    }
                }
            }
            case "Soul" -> {
                for (int k = 0; k < Math.max(1, per / 3); k++) {
                    level.addParticle(ParticleTypes.SOUL, x + (rnd.nextDouble() - 0.5) * 0.8, y + rnd.nextDouble() * h,
                            z + (rnd.nextDouble() - 0.5) * 0.8, 0, 0.03 + rnd.nextDouble() * 0.04, 0);
                }
            }
            case "Fireworks" -> {
                if (age[i] < 3) {
                    for (int k = 0; k < Math.max(8, (int) (amount.get() / 3)); k++) {
                        double th = rnd.nextDouble() * Math.PI * 2, zz = rnd.nextDouble() * 2 - 1, s = Math.sqrt(1 - zz * zz);
                        double sp = 0.18 * sz;
                        level.addParticle(ParticleTypes.FIREWORK, x, y + h / 2, z, s * Math.cos(th) * sp, zz * sp, s * Math.sin(th) * sp);
                    }
                }
            }
            case "Spiral" -> {
                double top = h + 1.5;
                for (int strand = 0; strand < 2; strand++) {
                    for (int k = 0; k < 3; k++) {
                        double tt = Math.max(0, t - k * 0.012);
                        double a = tt * 14 + strand * Math.PI;
                        double r = sz * 0.6 * (1 - 0.3 * tt);
                        level.addParticle(dust, x + Math.cos(a) * r, y + tt * top, z + Math.sin(a) * r, 0, 0, 0);
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    public void overlay(GuiGraphics g, Minecraft mc) {
        if (flashStart == 0) return;
        long dt = System.currentTimeMillis() - flashStart;
        if (dt > 350) {
            flashStart = 0;
            return;
        }
        float a = flashStrength.f() * (1f - dt / 350f);
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), Draw.alpha(0xFF000000 | colorAt(0f), a));
    }
}
