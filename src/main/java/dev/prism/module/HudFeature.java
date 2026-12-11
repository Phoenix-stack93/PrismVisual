package dev.prism.module;

import com.google.gson.JsonObject;
import dev.prism.config.ConfigManager;
import dev.prism.util.Draw;
import dev.prism.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** HUD-элемент с позицией, которая сохраняется в конфиге. */
public abstract class HudFeature extends Feature {
    public int x, y;
    private final int defX, defY;
    public int w = 60, h = 13;

    protected HudFeature(String name, String description, int x, int y) {
        super(name, description, Category.HUD, false);
        this.x = x;
        this.y = y;
        this.defX = x;
        this.defY = y;
    }

    public abstract void render(GuiGraphics g, Minecraft mc);

    public void moveTo(int nx, int ny) {
        x = nx;
        y = ny;
        ConfigManager.markDirty();
    }

    protected void pill(GuiGraphics g, Minecraft mc, String text) {
        w = mc.font.width(text) + 12;
        h = 13;
        Draw.rrect(g, x, y, w, h, 4, Draw.alpha(Theme.card(), Theme.opacity()));
        g.fill(x + 3, y + 3, x + 4, y + h - 3, Theme.accent(0f));
        g.drawString(mc.font, text, x + 8, y + 3, 0xFFFFFFFF, true);
    }

    @Override
    public void reset() {
        super.reset();
        x = defX;
        y = defY;
    }

    @Override
    public JsonObject save() {
        JsonObject o = super.save();
        o.addProperty("x", x);
        o.addProperty("y", y);
        return o;
    }

    @Override
    public void load(JsonObject o) {
        super.load(o);
        try {
            if (o.has("x")) x = o.get("x").getAsInt();
            if (o.has("y")) y = o.get("y").getAsInt();
        } catch (Exception ignored) {
        }
    }
}
