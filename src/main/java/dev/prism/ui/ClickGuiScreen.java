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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Главное меню: верхние вкладки, сетка модулей в две колонки, страница настроек модуля. */
public class ClickGuiScreen extends Screen {
    private static final int T_TAB = 0, T_ROW = 1, T_DOTS = 2, T_BOOL = 3, T_SLIDER = 4, T_MODE = 5,
            T_HUE = 6, T_SWATCH = 7, T_SEARCH = 8, T_RESET = 9, T_GEAR = 10, T_BACK = 11, T_DETAIL_TOGGLE = 12, T_HELP = 13;
    private static final int[] SWATCHES = {0x7C5CFF, 0xFF4D6D, 0xFFB703, 0x2EC4B6, 0x4CC9F0, 0x80ED99, 0xFFFFFF, 0xFF8FA3};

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
    private float fade = 1f;

    private Category cat = Category.VISUALS;
    private Category returnCat = Category.VISUALS;
    private Feature open = null;
    private boolean searchOpen = false;
    private String search = "";
    private float scroll = 0f, scrollTarget = 0f;

    private Object dragObj;
    private int dragX, dragW;
    private int listY, listH;
    private String tip;
    private int tipX, tipY;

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
        dragObj = null;
        ConfigManager.saveNow();
    }

    private int c(int argb) {
        return Draw.alpha(argb, fade);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(this.font, s, x, y, c(color), false);
    }

    private boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void resetScroll() {
        scroll = scrollTarget = 0f;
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

        g.fill(0, 0, width, height, Draw.alpha(0xFF000000, 0.45f * e));

        g.pose().pushMatrix();
        float k = 0.95f + 0.05f * e;
        g.pose().translate(width / 2f, height / 2f);
        g.pose().scale(s * k, s * k);
        g.pose().translate(-vw / 2f, -vh / 2f);

        int pw = Math.min(Mth.clamp((int) (vw * 0.55f), 380, 560), vw - 10);
        int ph = Math.min(Mth.clamp((int) (pw * 0.64f), 250, 360), vh - 10);
        int px = (vw - pw) / 2, py = (vh - ph) / 2;
        hits.clear();
        tip = null;

        float op = Theme.opacity();
        int accent = Theme.accent(0f);
        Draw.rrect(g, px - 1, py - 1, pw + 2, ph + 2, 9, c(0x16FFFFFF));
        Draw.rrect(g, px, py, pw, ph, 8, c(Draw.alpha(Theme.bg(), op)));

        drawTopBar(g, px, py, pw, vmx, vmy, accent);
        g.fill(px + 1, py + 32, px + pw - 1, py + 33, c(0x14FFFFFF));

        listY = py + 40;
        listH = ph - 48;
        int total;
        g.enableScissor(px + 6, listY, px + pw - 6, listY + listH);
        if (open != null) total = drawDetail(g, open, px + 14, listY - Math.round(scroll), pw - 28, vmx, vmy, dts, accent);
        else total = drawGrid(g, px + 14, listY - Math.round(scroll), pw - 28, vmx, vmy, dts, accent);
        g.disableScissor();
        if (tip != null) drawTip(g, px, py, pw);

        float maxScroll = Math.max(0, total - listH);
        scrollTarget = Mth.clamp(scrollTarget, 0f, maxScroll);
        scroll += (scrollTarget - scroll) * Math.min(1f, dts * 14f);

        g.pose().popMatrix();
    }

    private void drawTopBar(GuiGraphics g, int px, int py, int pw, int mx, int my, int accent) {
        // логотип: «эквалайзер» из 5 полосок
        int[] bars = {4, 9, 13, 7, 4};
        for (int i = 0; i < bars.length; i++) {
            g.fill(px + 14 + i * 3, py + 16 - bars[i] / 2, px + 16 + i * 3, py + 16 - bars[i] / 2 + bars[i], c(accent));
        }

        int tx = px + 40;
        if (searchOpen) {
            int fw = pw - 40 - 100;
            Draw.rrect(g, tx, py + 8, fw, 17, 5, c(Theme.card()));
            boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
            String t = search.isEmpty() ? "Search..." : search + (caret ? "_" : "");
            text(g, t, tx + 7, py + 12, search.isEmpty() ? Theme.textDim() : Theme.text());
        } else {
            for (Category ct : Category.values()) {
                if (!ct.tab) continue;
                int w = this.font.width(ct.title);
                boolean sel = open == null ? ct == cat : ct == returnCat && cat != Category.SETTINGS;
                boolean hov = inside(mx, my, tx - 6, py + 6, w + 12, 20);
                int col = sel ? 0xFFFFFFFF : (hov ? Theme.text() : Theme.textDim());
                text(g, ct.title, tx, py + 12, col);
                if (sel) Draw.rrect(g, tx, py + 24, w, 2, 1, c(accent));
                hits.add(new Hit(tx - 6, py + 6, w + 12, 22, T_TAB, ct, 0, false));
                tx += w + 18;
            }
        }

        // поиск
        int sx = px + pw - 84, sy = py + 11;
        int ic = (searchOpen || inside(mx, my, sx - 4, sy - 4, 18, 18)) ? 0xFFFFFFFF : Theme.textDim();
        Draw.rrect(g, sx, sy, 8, 8, 4, c(ic));
        Draw.rrect(g, sx + 1, sy + 1, 6, 6, 3, c(Draw.alpha(Theme.bg(), 1f)));
        g.fill(sx + 7, sy + 8, sx + 9, sy + 10, c(ic));
        g.fill(sx + 9, sy + 10, sx + 11, sy + 12, c(ic));
        hits.add(new Hit(sx - 4, sy - 4, 18, 18, T_SEARCH, null, 0, false));

        // настройки (шестерёнка)
        int gx = px + pw - 58, gy = sy;
        int gc = (cat == Category.SETTINGS || inside(mx, my, gx - 4, gy - 4, 18, 18)) ? 0xFFFFFFFF : Theme.textDim();
        Draw.rrect(g, gx + 1, gy + 1, 9, 9, 4, c(gc));
        Draw.rrect(g, gx + 3, gy + 3, 5, 5, 2, c(Theme.bg()));
        g.fill(gx + 5, gy - 1, gx + 6, gy + 2, c(gc));
        g.fill(gx + 5, gy + 9, gx + 6, gy + 12, c(gc));
        g.fill(gx - 1, gy + 5, gx + 2, gy + 6, c(gc));
        g.fill(gx + 9, gy + 5, gx + 12, gy + 6, c(gc));
        hits.add(new Hit(gx - 4, gy - 4, 18, 18, T_GEAR, null, 0, false));

        // аватар
        int ax = px + pw - 34;
        Draw.rrect(g, ax, py + 8, 18, 18, 9, c(Draw.alpha(accent, 0.55f)));
        String name = this.minecraft.getUser() != null ? this.minecraft.getUser().getName() : "P";
        String ch = name.isEmpty() ? "P" : name.substring(0, 1).toUpperCase(Locale.ROOT);
        text(g, ch, ax + 9 - this.font.width(ch) / 2, py + 13, 0xFFFFFFFF);
    }

    // ---- сетка модулей

    private int drawGrid(GuiGraphics g, int x, int y0, int w, int mx, int my, float dts, int accent) {
        shown.clear();
        String q = search.toLowerCase(Locale.ROOT);
        boolean searching = searchOpen && !q.isEmpty();
        for (int i = 0; i < ModuleManager.ALL.size(); i++) {
            Feature f = ModuleManager.ALL.get(i);
            if (searching ? f.name.toLowerCase(Locale.ROOT).contains(q) : f.category == cat) shown.add(f);
        }
        if (shown.isEmpty()) {
            text(g, searching ? "Nothing found." : "No modules in this category yet.", x + 2, y0 + 4, Theme.textDim());
            return 0;
        }
        int gap = 6, colW = (w - gap) / 2, rowH = 22;
        for (int i = 0; i < shown.size(); i++) {
            Feature m = shown.get(i);
            int cx = x + (i % 2) * (colW + gap);
            int cy = y0 + (i / 2) * (rowH + gap);
            if (cy + rowH < listY || cy > listY + listH) continue;
            m.anim += ((m.isEnabled() ? 1f : 0f) - m.anim) * Math.min(1f, dts * 14f);
            boolean hov = inside(mx, my, cx, cy, colW, rowH) && my >= listY && my < listY + listH;
            Draw.rrect(g, cx, cy, colW, rowH, 6, c(Draw.alpha(hov ? Theme.cardHover() : Theme.card(), Theme.opacity())));
            text(g, m.name, cx + 9, cy + 7, Draw.lerp(Theme.textDim() | 0xFF000000, 0xFFFFFFFF, m.anim));

            int right = cx + colW - 8;
            if (!m.alwaysOn) {
                toggle(g, right - 22, cy + 6, m.anim, accent);
                right -= 30;
            }
            if (!m.settings().isEmpty()) {
                boolean dh = inside(mx, my, right - 14, cy + 3, 16, 16);
                int dc = dh ? 0xFFFFFFFF : Theme.textDim();
                g.fill(right - 11, cy + 10, right - 9, cy + 12, c(dc));
                g.fill(right - 6, cy + 10, right - 4, cy + 12, c(dc));
                g.fill(right - 1, cy + 10, right + 1, cy + 12, c(dc));
                hits.add(new Hit(right - 14, cy + 3, 16, 16, T_DOTS, m, 0, true));
                right -= 22;
            }
            // значок «?» с описанием
            int hx = right - 12, hy = cy + 5;
            boolean qh = inside(mx, my, hx - 2, hy - 2, 16, 16) && my >= listY && my < listY + listH;
            Draw.rrect(g, hx, hy, 12, 12, 6, c(qh ? Draw.alpha(accent, 0.55f) : 0x2EFFFFFF));
            text(g, "?", hx + 6 - this.font.width("?") / 2, hy + 2, qh ? 0xFFFFFFFF : Theme.textDim());
            hits.add(new Hit(hx - 2, hy - 2, 16, 16, T_HELP, m, 0, true));
            if (qh) {
                tip = m.description;
                tipX = hx + 6;
                tipY = cy;
            }
            hits.add(new Hit(cx, cy, colW, rowH, T_ROW, m, 0, true));
        }
        return ((shown.size() + 1) / 2) * (rowH + gap);
    }

    private void drawTip(GuiGraphics g, int px, int py, int pw) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : tip.split(" ")) {
            String test = cur.length() == 0 ? word : cur + " " + word;
            if (this.font.width(test) > 170 && cur.length() > 0) {
                lines.add(cur.toString());
                cur.setLength(0);
                cur.append(word);
            } else {
                cur.setLength(0);
                cur.append(test);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        int tw = 0;
        for (String l : lines) tw = Math.max(tw, this.font.width(l));
        int w = tw + 14, h = lines.size() * 10 + 8;
        int x = Mth.clamp(tipX - w / 2, px + 4, px + pw - w - 4);
        int y = tipY - h - 5;
        if (y < py + 36) y = tipY + 27;
        Draw.rrect(g, x - 1, y - 1, w + 2, h + 2, 6, c(0x30FFFFFF));
        Draw.rrect(g, x, y, w, h, 6, c(0xF807080B));
        for (int i = 0; i < lines.size(); i++) text(g, lines.get(i), x + 7, y + 4 + i * 10, Theme.text());
    }

    private void toggle(GuiGraphics g, int x, int y, float a, int accent) {
        Draw.rrect(g, x, y, 22, 10, 5, c(Draw.lerp(0xFF2E3039, accent, a)));
        Draw.rrect(g, x + 1 + Math.round(12 * a), y + 1, 8, 8, 4, c(0xFFFFFFFF));
    }

    // ---- страница настроек модуля

    private int drawDetail(GuiGraphics g, Feature m, int x, int y0, int w, int mx, int my, float dts, int accent) {
        // шапка страницы
        boolean bh = inside(mx, my, x, y0, 50, 18);
        text(g, "< Back", x + 2, y0 + 5, bh ? 0xFFFFFFFF : Theme.textDim());
        hits.add(new Hit(x, y0, 50, 18, T_BACK, null, 0, true));
        String title = m.name;
        text(g, title, x + w / 2 - this.font.width(title) / 2, y0 + 5, 0xFFFFFFFF);
        if (!m.alwaysOn) {
            m.anim += ((m.isEnabled() ? 1f : 0f) - m.anim) * Math.min(1f, dts * 14f);
            toggle(g, x + w - 24, y0 + 4, m.anim, accent);
            hits.add(new Hit(x + w - 28, y0, 28, 18, T_DETAIL_TOGGLE, m, 0, true));
        }
        text(g, m.description, x + 2, y0 + 22, Theme.textDim());

        int ry = y0 + 38;
        int ph = m.previewHeight();
        if (ph > 0) {
            if (y0 + 34 + ph > listY && y0 + 34 < listY + listH) {
                g.enableScissor(x, Math.max(listY, y0 + 34), x + w, Math.min(listY + listH, y0 + 34 + ph));
                m.drawPreview(g, x, y0 + 34, w, ph, fade);
                g.disableScissor();
            }
            ry = y0 + 34 + ph + 6;
        }
        for (Setting st : m.settings()) {
            int rh = rowHeight(st);
            Draw.rrect(g, x, ry, w, rh - 3, 6, c(Draw.alpha(Theme.card(), Theme.opacity())));
            if (st instanceof BoolSetting b) {
                b.anim += ((b.get() ? 1f : 0f) - b.anim) * Math.min(1f, dts * 14f);
                text(g, b.name, x + 9, ry + 5, Theme.text());
                toggle(g, x + w - 31, ry + 4, b.anim, accent);
                hits.add(new Hit(x, ry, w, rh - 3, T_BOOL, b, 0, true));
            } else if (st instanceof NumSetting n) {
                if (Float.isNaN(n.shown)) n.shown = n.f();
                n.shown += (n.f() - n.shown) * Math.min(1f, dts * 16f);
                text(g, n.name, x + 9, ry + 4, Theme.text());
                String v = n.display();
                text(g, v, x + w - 9 - this.font.width(v), ry + 4, Theme.textDim());
                int bx = x + 9, bw = w - 18, by = ry + 17;
                Draw.rrect(g, bx, by, bw, 4, 2, c(0xFF2B2E3A));
                float frac = (float) ((n.shown - n.min) / (n.max - n.min));
                int fw = Math.max(4, Math.round(bw * Mth.clamp(frac, 0f, 1f)));
                Draw.rrect(g, bx, by, fw, 4, 2, c(accent));
                Draw.rrect(g, bx + fw - 4, by - 2, 8, 8, 4, c(0xFFFFFFFF));
                hits.add(new Hit(bx, ry + 12, bw, 14, T_SLIDER, n, 0, true));
            } else if (st instanceof ModeSetting md) {
                text(g, md.name, x + 9, ry + 5, Theme.text());
                String v = "< " + md.get() + " >";
                int vw2 = this.font.width(v) + 12;
                Draw.rrect(g, x + w - 8 - vw2, ry + 2, vw2, 15, 5, c(0xFF2B2E3A));
                text(g, v, x + w - 8 - vw2 + 6, ry + 6, Theme.text());
                hits.add(new Hit(x, ry, w, rh - 3, T_MODE, md, 0, true));
            } else if (st instanceof ColorSetting col) {
                text(g, col.name, x + 9, ry + 4, Theme.text());
                Draw.rrect(g, x + w - 9 - 20, ry + 4, 20, 9, 3, c(col.argb()));
                int bx = x + 9, bw = w - 18;
                for (int i = 0; i < bw; i += 2) {
                    g.fill(bx + i, ry + 17, bx + Math.min(bw, i + 2), ry + 24, c(Draw.hsv(i / (float) bw, 0.85f, 1f)));
                }
                hits.add(new Hit(bx, ry + 15, bw, 11, T_HUE, col, 0, true));
                for (int i = 0; i < SWATCHES.length; i++) {
                    int sx = bx + i * 14;
                    Draw.rrect(g, sx, ry + 28, 10, 10, 3, c(0xFF000000 | SWATCHES[i]));
                    hits.add(new Hit(sx, ry + 28, 10, 10, T_SWATCH, col, i, true));
                }
            }
            ry += rh;
        }
        Draw.rrect(g, x, ry + 2, 92, 15, 5, c(0xFF2B2E3A));
        text(g, "Reset module", x + 9, ry + 6, Theme.textDim());
        hits.add(new Hit(x, ry + 2, 92, 15, T_RESET, m, 0, true));
        return (ry + 24) - y0;
    }

    private int rowHeight(Setting st) {
        if (st instanceof NumSetting) return 29;
        if (st instanceof ColorSetting) return 44;
        return 21;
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
            switch (h.type()) {
                case T_TAB -> {
                    cat = (Category) h.obj();
                    returnCat = cat;
                    open = null;
                    searchOpen = false;
                    search = "";
                    resetScroll();
                }
                case T_SEARCH -> {
                    searchOpen = !searchOpen;
                    if (!searchOpen) search = "";
                    else open = null;
                    resetScroll();
                }
                case T_GEAR -> {
                    if (cat != Category.SETTINGS) returnCat = cat == Category.SETTINGS ? returnCat : cat;
                    cat = Category.SETTINGS;
                    open = ModuleManager.INTERFACE;
                    searchOpen = false;
                    search = "";
                    resetScroll();
                }
                case T_BACK -> {
                    open = null;
                    cat = returnCat;
                    resetScroll();
                }
                case T_ROW -> {
                    Feature m = (Feature) h.obj();
                    if (btn == 1 || m.alwaysOn) {
                        if (!m.settings().isEmpty()) openModule(m);
                    } else m.toggle();
                }
                case T_DOTS -> openModule((Feature) h.obj());
                case T_DETAIL_TOGGLE -> ((Feature) h.obj()).toggle();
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
        return true;
    }

    private void openModule(Feature m) {
        if (cat != Category.SETTINGS) returnCat = cat;
        open = m;
        searchOpen = false;
        search = "";
        resetScroll();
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
        if (key == 256) { // ESC
            if (searchOpen) {
                if (search.isEmpty()) searchOpen = false;
                else search = "";
                resetScroll();
            } else if (open != null) {
                open = null;
                cat = returnCat;
                resetScroll();
            } else startClose();
            return true;
        }
        if (searchOpen) {
            if (key == 259 && !search.isEmpty()) { // Backspace
                search = search.substring(0, search.length() - 1);
                resetScroll();
            }
            return true;
        }
        if (PrismClient.OPEN_KEY.matches(event)) startClose();
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (searchOpen && event.codepoint() >= 32 && search.length() < 24) {
            search += new String(Character.toChars(event.codepoint()));
            resetScroll();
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
