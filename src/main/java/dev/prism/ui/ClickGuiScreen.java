package dev.prism.ui;

import dev.prism.PrismClient;
import dev.prism.config.ConfigManager;
import dev.prism.module.Category;
import dev.prism.module.Feature;
import dev.prism.module.ModuleManager;
import dev.prism.setting.BoolSetting;
import dev.prism.setting.ColorSetting;
import dev.prism.setting.ModeSetting;
import dev.prism.setting.NumSetting;
import dev.prism.setting.Setting;
import dev.prism.util.Draw;
import dev.prism.util.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** Главное меню мода: категории, поиск, модули и их настройки. */
public class ClickGuiScreen extends Screen {
    private static final int T_TAB = 0, T_TOGGLE = 1, T_EXPAND = 2, T_BOOL = 3, T_SLIDER = 4,
            T_MODE = 5, T_HUE = 6, T_SWATCH = 7, T_SEARCH = 8, T_RESET = 9;
    private static final int[] SWATCHES = {0x7C5CFF, 0xFF4D6D, 0xFFB703, 0x2EC4B6, 0x4CC9F0, 0x80ED99, 0xFFFFFF, 0xFF8FA3};
    private static final int SIDE_W = 108;

    private record Hit(int x, int y, int w, int h, int type, Object obj, int arg, boolean content) {
        boolean in(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private final List<Feature> shown = new ArrayList<>();

    private float anim = 0f;
    private boolean closing = false;
    private long last = System.nanoTime();

    private Category cat = Category.COMBAT;
    private String search = "";
    private boolean searchFocus = false;
    private float scroll = 0f, scrollTarget = 0f;

    private Object dragObj;
    private int dragX, dragW;

    // область списка (виртуальные координаты) — для проверки кликов
    private int listY, listH;
    private float fade = 1f;

    public ClickGuiScreen() {
        super(Component.literal("Prism Visuals"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private void startClose() {
        closing = true;
        searchFocus = false;
        dragObj = null;
        ConfigManager.saveNow();
    }

    private int c(int argb) {
        return Draw.alpha(argb, fade);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(this.font, s, x, y, c(color), false);
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        long now = System.nanoTime();
        float dts = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;

        anim = Mth.clamp(anim + (closing ? -dts : dts) * 5f, 0f, 1f);
        if (closing && anim <= 0f) {
            this.minecraft.setScreen(null);
            return;
        }
        float e = 1f - (float) Math.pow(1f - anim, 3);
        fade = e;

        float s = Theme.guiScale();
        int vw = (int) (width / s), vh = (int) (height / s);
        int vmx = (int) (mouseX / s), vmy = (int) (mouseY / s);

        g.fill(0, 0, width, height, Draw.alpha(0xFF000000, 0.5f * e));

        g.pose().pushMatrix();
        float k = 0.94f + 0.06f * e;
        g.pose().translate(width / 2f, height / 2f);
        g.pose().scale(s * k, s * k);
        g.pose().translate(-vw / 2f, -vh / 2f);

        int pw = Math.min(Mth.clamp((int) (vw * 0.72f), 380, 600), vw - 10);
        int ph = Math.min(Mth.clamp((int) (vh * 0.78f), 260, 400), vh - 10);
        int px = (vw - pw) / 2, py = (vh - ph) / 2;
        int cx = px + SIDE_W + 10;
        int cw = pw - SIDE_W - 20;

        hits.clear();

        float op = Theme.opacity();
        Draw.rrect(g, px, py, pw, ph, 10, c(Draw.alpha(Theme.bg(), op)));
        Draw.rrect(g, px, py, SIDE_W, ph, 10, c(Draw.alpha(Theme.panel(), op)));
        g.fill(px + SIDE_W - 10, py, px + SIDE_W, py + ph, c(Draw.alpha(Theme.panel(), op)));

        int accent = Theme.accent(0f);
        text(g, "PRISM", px + 14, py + 14, accent);
        text(g, "visuals", px + 14, py + 25, Theme.textDim());

        // категории
        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            Category ct = cats[i];
            int ty = py + 48 + i * 24;
            boolean sel = ct == cat && search.isEmpty();
            boolean hov = inside(vmx, vmy, px + 8, ty, SIDE_W - 16, 20);
            if (sel) Draw.rrect(g, px + 8, ty, SIDE_W - 16, 20, 6, c(Draw.alpha(accent, 0.25f)));
            else if (hov) Draw.rrect(g, px + 8, ty, SIDE_W - 16, 20, 6, c(Theme.card()));
            text(g, ct.title, px + 16, ty + 6, sel ? 0xFFFFFFFF : Theme.textDim());
            hits.add(new Hit(px + 8, ty, SIDE_W - 16, 20, T_TAB, ct, 0, false));
        }
        text(g, "Profile: " + ConfigManager.profile(), px + 14, py + ph - 16, Theme.textDim());

        // поиск
        Draw.rrect(g, cx, py + 10, cw, 20, 6, c(Theme.card()));
        String shownSearch = search.isEmpty() && !searchFocus ? "Search modules..." : search
                + (searchFocus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        text(g, shownSearch, cx + 8, py + 16, search.isEmpty() ? Theme.textDim() : Theme.text());
        hits.add(new Hit(cx, py + 10, cw, 20, T_SEARCH, null, 0, false));

        // список модулей
        listY = py + 38;
        listH = ph - 46;
        shown.clear();
        String q = search.toLowerCase(java.util.Locale.ROOT);
        for (int i = 0; i < ModuleManager.ALL.size(); i++) {
            Feature f = ModuleManager.ALL.get(i);
            if (q.isEmpty() ? f.category == cat : f.name.toLowerCase(java.util.Locale.ROOT).contains(q)) shown.add(f);
        }

        g.enableScissor(cx - 4, listY, cx + cw + 4, listY + listH);
        int y = listY - Math.round(scroll);
        int total = 0;
        if (shown.isEmpty()) {
            text(g, q.isEmpty() ? "No modules in this category yet." : "Nothing found.", cx + 4, listY + 6, Theme.textDim());
        }
        for (int i = 0; i < shown.size(); i++) {
            Feature m = shown.get(i);
            m.anim += ((m.isEnabled() ? 1f : 0f) - m.anim) * Math.min(1f, dts * 14f);
            float expTarget = m.expanded ? 1f : 0f;
            m.expandAnim += (expTarget - m.expandAnim) * Math.min(1f, dts * 14f);
            if (Math.abs(m.expandAnim - expTarget) < 0.01f) m.expandAnim = expTarget;

            int sh = settingsHeight(m);
            int cardH = 26 + (m.expandAnim > 0f ? Math.round((sh + 6) * m.expandAnim) : 0);
            if (y + cardH > listY && y < listY + listH) {
                drawCard(g, m, cx, y, cw, cardH, sh, vmx, vmy, dts);
            }
            y += cardH + 6;
            total += cardH + 6;
        }
        g.disableScissor();

        float maxScroll = Math.max(0, total - listH);
        scrollTarget = Mth.clamp(scrollTarget, 0f, maxScroll);
        scroll += (scrollTarget - scroll) * Math.min(1f, dts * 14f);

        g.pose().popMatrix();
    }

    private boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int settingsHeight(Feature m) {
        int h = 0;
        for (Setting st : m.settings()) h += rowHeight(st);
        return h + 20; // кнопка Reset
    }

    private int rowHeight(Setting st) {
        if (st instanceof NumSetting) return 26;
        if (st instanceof ColorSetting) return 40;
        return 18;
    }

    private void drawCard(GuiGraphics g, Feature m, int x, int y, int w, int cardH, int sh, int mx, int my, float dts) {
        boolean hoverHead = inside(mx, my, x, y, w, 26) && my >= listY && my < listY + listH;
        Draw.rrect(g, x, y, w, cardH, 7, c(Draw.alpha(hoverHead ? Theme.cardHover() : Theme.card(), Theme.opacity() + 0.05f)));

        int accent = Theme.accent(0f);
        if (m.anim > 0.02f) Draw.rrect(g, x + 6, y + 7, 3, 12, 1, c(Draw.alpha(accent, m.anim)));
        text(g, m.name, x + 16, y + 5, Theme.text());
        text(g, m.description, x + 16, y + 15, Theme.textDim());

        // стрелка раскрытия
        text(g, m.expanded ? "v" : ">", x + w - 46, y + 9, Theme.textDim());
        hits.add(new Hit(x + w - 54, y, 20, 26, T_EXPAND, m, 0, true));

        // переключатель
        if (!m.alwaysOn) {
            int sx = x + w - 34, sy = y + 8;
            int track = Draw.lerp(0xFF3A3D4A, accent, m.anim);
            Draw.rrect(g, sx, sy, 24, 10, 5, c(track));
            int kx = sx + 1 + Math.round(14 * m.anim);
            Draw.rrect(g, kx, sy + 1, 8, 8, 4, c(0xFFFFFFFF));
            hits.add(new Hit(x + w - 36, y, 36, 26, T_TOGGLE, m, 0, true));
            hits.add(new Hit(x, y, w - 54, 26, T_TOGGLE, m, 0, true));
        } else {
            hits.add(new Hit(x, y, w - 54, 26, T_EXPAND, m, 0, true));
            text(g, "always on", x + w - 90, y + 9, Theme.textDim());
        }

        if (m.expandAnim <= 0.02f) return;
        g.enableScissor(x, y + 26, x + w, y + cardH);
        int ry = y + 30;
        boolean live = m.expandAnim >= 0.99f;
        for (Setting st : m.settings()) {
            if (st instanceof BoolSetting b) {
                b.anim += ((b.get() ? 1f : 0f) - b.anim) * Math.min(1f, dts * 14f);
                text(g, b.name, x + 12, ry + 4, Theme.text());
                int sx = x + w - 34;
                Draw.rrect(g, sx, ry + 3, 24, 10, 5, c(Draw.lerp(0xFF3A3D4A, accent, b.anim)));
                Draw.rrect(g, sx + 1 + Math.round(14 * b.anim), ry + 4, 8, 8, 4, c(0xFFFFFFFF));
                if (live) hits.add(new Hit(x + 8, ry, w - 16, 18, T_BOOL, b, 0, true));
            } else if (st instanceof NumSetting n) {
                if (Float.isNaN(n.shown)) n.shown = n.f();
                n.shown += (n.f() - n.shown) * Math.min(1f, dts * 16f);
                text(g, n.name, x + 12, ry + 2, Theme.text());
                String v = n.display();
                text(g, v, x + w - 12 - this.font.width(v), ry + 2, Theme.textDim());
                int bx = x + 12, bw = w - 24, by = ry + 15;
                Draw.rrect(g, bx, by, bw, 5, 2, c(0xFF2B2E3A));
                float frac = (float) ((n.shown - n.min) / (n.max - n.min));
                int fw = Math.max(4, Math.round(bw * Mth.clamp(frac, 0f, 1f)));
                Draw.rrect(g, bx, by, fw, 5, 2, c(accent));
                Draw.rrect(g, bx + fw - 4, by - 1, 7, 7, 3, c(0xFFFFFFFF));
                if (live) hits.add(new Hit(bx, ry + 10, bw, 14, T_SLIDER, n, 0, true));
            } else if (st instanceof ModeSetting md) {
                text(g, md.name, x + 12, ry + 4, Theme.text());
                String v = "< " + md.get() + " >";
                int vw2 = this.font.width(v) + 12;
                Draw.rrect(g, x + w - 12 - vw2, ry + 1, vw2, 15, 5, c(0xFF2B2E3A));
                text(g, v, x + w - 12 - vw2 + 6, ry + 5, Theme.text());
                if (live) hits.add(new Hit(x + 8, ry, w - 16, 18, T_MODE, md, 0, true));
            } else if (st instanceof ColorSetting col) {
                text(g, col.name, x + 12, ry + 2, Theme.text());
                Draw.rrect(g, x + w - 12 - 20, ry + 1, 20, 9, 3, c(col.argb()));
                int bx = x + 12, bw = w - 24;
                for (int i = 0; i < bw; i += 2) {
                    g.fill(bx + i, ry + 14, bx + Math.min(bw, i + 2), ry + 21, c(Draw.hsv(i / (float) bw, 0.85f, 1f)));
                }
                if (live) hits.add(new Hit(bx, ry + 12, bw, 11, T_HUE, col, 0, true));
                for (int i = 0; i < SWATCHES.length; i++) {
                    int sx = bx + i * 14;
                    Draw.rrect(g, sx, ry + 26, 11, 11, 3, c(0xFF000000 | SWATCHES[i]));
                    if (live) hits.add(new Hit(sx, ry + 26, 11, 11, T_SWATCH, col, i, true));
                }
            }
            ry += rowHeight(st);
        }
        // кнопка сброса
        Draw.rrect(g, x + 12, ry + 2, 90, 14, 5, c(0xFF2B2E3A));
        text(g, "Reset module", x + 20, ry + 5, Theme.textDim());
        if (live) hits.add(new Hit(x + 12, ry + 2, 90, 14, T_RESET, m, 0, true));
        g.disableScissor();
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float s = Theme.guiScale();
        int mx = (int) (event.x() / s), my = (int) (event.y() / s);
        int btn = event.button();
        boolean inList = my >= listY && my < listY + listH;

        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.in(mx, my)) continue;
            if (h.content() && !inList) continue;
            searchFocus = h.type() == T_SEARCH;
            switch (h.type()) {
                case T_TAB -> {
                    cat = (Category) h.obj();
                    search = "";
                    scroll = scrollTarget = 0f;
                }
                case T_TOGGLE -> {
                    Feature m = (Feature) h.obj();
                    if (btn == 1) m.expanded = !m.expanded;
                    else m.toggle();
                }
                case T_EXPAND -> {
                    Feature m = (Feature) h.obj();
                    m.expanded = !m.expanded;
                }
                case T_BOOL -> ((BoolSetting) h.obj()).toggle();
                case T_MODE -> ((ModeSetting) h.obj()).cycle(btn == 1 ? -1 : 1);
                case T_SLIDER, T_HUE -> {
                    dragObj = h.obj();
                    dragX = h.x();
                    dragW = h.w();
                    applyDrag(mx);
                }
                case T_SWATCH -> ((ColorSetting) h.obj()).set(SWATCHES[h.arg()]);
                case T_RESET -> ((Feature) h.obj()).reset();
                default -> {
                }
            }
            return true;
        }
        searchFocus = false;
        return true;
    }

    private void applyDrag(int vmx) {
        if (dragObj == null || dragW <= 0) return;
        double t = Mth.clamp((vmx - dragX) / (double) dragW, 0.0, 1.0);
        if (dragObj instanceof NumSetting n) n.set(n.min + t * (n.max - n.min));
        else if (dragObj instanceof ColorSetting col) col.set(Draw.hsv((float) t * 0.999f, 0.85f, 1f));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragObj != null) {
            applyDrag((int) (event.x() / Theme.guiScale()));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragObj = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrollTarget -= (float) scrollY * 30f;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (searchFocus) {
            if (key == 256) { // ESC
                if (search.isEmpty()) searchFocus = false;
                else search = "";
                scroll = scrollTarget = 0f;
                return true;
            }
            if (key == 259 && !search.isEmpty()) { // Backspace
                search = search.substring(0, search.length() - 1);
                scroll = scrollTarget = 0f;
                return true;
            }
            return true;
        }
        if (key == 256 || PrismClient.OPEN_KEY.matches(event)) {
            startClose();
            return true;
        }
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (searchFocus && event.codepoint() >= 32 && search.length() < 24) {
            search += new String(Character.toChars(event.codepoint()));
            scroll = scrollTarget = 0f;
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        ConfigManager.saveNow();
        super.onClose();
    }
}
