package dev.prism.module;

import com.google.gson.JsonObject;
import dev.prism.config.ConfigManager;
import dev.prism.setting.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Один визуальный модуль (функция) с настройками. */
public abstract class Feature {
    public final String name;
    public final String description;
    public final Category category;
    /** Модуль, который нельзя выключить (например, оформление). */
    public final boolean alwaysOn;

    private boolean enabled;
    private boolean defEnabled;
    public float anim;
    public float expandAnim;
    public boolean expanded;
    protected final List<Setting> settings = new ArrayList<>();

    protected Feature(String name, String description, Category category, boolean alwaysOn) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.alwaysOn = alwaysOn;
        this.enabled = alwaysOn;
        this.defEnabled = alwaysOn;
        this.anim = enabled ? 1f : 0f;
    }

    /** Задаёт, включён ли модуль по умолчанию. */
    protected void setDefaultEnabled(boolean v) {
        defEnabled = v || alwaysOn;
        enabled = defEnabled;
        anim = enabled ? 1f : 0f;
    }

    protected <T extends Setting> T add(T s) {
        settings.add(s);
        return s;
    }

    public List<Setting> settings() {
        return settings;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean v) {
        if (alwaysOn) v = true;
        if (v == enabled) return;
        enabled = v;
        ModuleManager.version++;
        if (v) onEnable();
        else onDisable();
        ConfigManager.markDirty();
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    /** Вызывается каждый клиентский тик, пока модуль включён и мир загружен. */
    public void onTick(Minecraft mc) {
    }

    /** Рисование поверх экрана (вспышки и т.п.), пока модуль включён. */
    public void overlay(GuiGraphics g, Minecraft mc) {
    }

    /** Высота окна предпросмотра в настройках модуля (0 — без предпросмотра). */
    public int previewHeight() {
        return 0;
    }

    /** Рисует живой предпросмотр эффекта в меню. */
    public void drawPreview(GuiGraphics g, int x, int y, int w, int h, float fade) {
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    public void reset() {
        for (Setting s : settings) s.reset();
        setEnabled(defEnabled);
    }

    public JsonObject save() {
        JsonObject o = new JsonObject();
        o.addProperty("enabled", enabled);
        JsonObject st = new JsonObject();
        for (Setting s : settings) st.add(s.name, s.save());
        o.add("settings", st);
        return o;
    }

    public void load(JsonObject o) {
        if (o.has("enabled") && !alwaysOn) {
            try {
                boolean v = o.get("enabled").getAsBoolean();
                if (v != enabled) {
                    enabled = v;
                    ModuleManager.version++;
                    if (v) onEnable();
                    else onDisable();
                }
            } catch (Exception ignored) {
            }
        }
        anim = enabled ? 1f : 0f;
        if (o.has("settings") && o.get("settings").isJsonObject()) {
            JsonObject st = o.getAsJsonObject("settings");
            for (Setting s : settings) if (st.has(s.name)) s.load(st.get(s.name));
        }
    }
}
