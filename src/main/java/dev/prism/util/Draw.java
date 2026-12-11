package dev.prism.util;

import net.minecraft.client.gui.GuiGraphics;

public final class Draw {
    private Draw() {
    }

    public static int alpha(int argb, float a) {
        if (a < 0f) a = 0f;
        if (a > 1f) a = 1f;
        int al = (int) (((argb >>> 24) & 0xFF) * a);
        return (al << 24) | (argb & 0xFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;
        int aa = (int) (((a >>> 24) & 255) + (((b >>> 24) & 255) - ((a >>> 24) & 255)) * t);
        int ar = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int ag = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int ab = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (aa << 24) | (ar << 16) | (ag << 8) | ab;
    }

    public static int hsv(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        float c = v * s;
        float x = c * (1f - Math.abs((h * 6f) % 2f - 1f));
        float m = v - c;
        float r, g, b;
        int i = (int) (h * 6f);
        switch (i) {
            case 0 -> { r = c; g = x; b = 0; }
            case 1 -> { r = x; g = c; b = 0; }
            case 2 -> { r = 0; g = c; b = x; }
            case 3 -> { r = 0; g = x; b = c; }
            case 4 -> { r = x; g = 0; b = c; }
            default -> { r = c; g = 0; b = x; }
        }
        int ri = (int) ((r + m) * 255f + 0.5f);
        int gi = (int) ((g + m) * 255f + 0.5f);
        int bi = (int) ((b + m) * 255f + 0.5f);
        return 0xFF000000 | (ri << 16) | (gi << 8) | bi;
    }

    /** Прямоугольник со скруглёнными углами (построчная заливка, без лишних аллокаций). */
    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0 || ((color >>> 24) & 0xFF) == 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    public static void circle(GuiGraphics g, float cx, float cy, float r, int color) {
        int ir = Math.max(1, Math.round(r));
        rrect(g, Math.round(cx) - ir, Math.round(cy) - ir, ir * 2, ir * 2, ir, color);
    }

    /** Мягкая светящаяся точка из трёх кругов. */
    public static void glowDot(GuiGraphics g, float cx, float cy, float r, int argb, float a) {
        circle(g, cx, cy, r * 2.4f, alpha(argb, a * 0.14f));
        circle(g, cx, cy, r * 1.6f, alpha(argb, a * 0.32f));
        circle(g, cx, cy, r, alpha(argb, a));
    }

    /** Детерминированное «случайное» число 0..1 по индексу. */
    public static double rand(int k) {
        double v = Math.sin(k * 12.9898) * 43758.5453;
        return v - Math.floor(v);
    }
}
