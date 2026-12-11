package dev.prism.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ColorSetting extends Setting {
    private final int def;
    private int rgb;

    public ColorSetting(String name, int rgb) {
        super(name);
        this.def = rgb & 0xFFFFFF;
        this.rgb = def;
    }

    /** RGB без альфа-канала. */
    public int get() {
        return rgb;
    }

    /** ARGB с полной непрозрачностью. */
    public int argb() {
        return 0xFF000000 | rgb;
    }

    public void set(int v) {
        v &= 0xFFFFFF;
        if (v != rgb) {
            rgb = v;
            changed();
        }
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(rgb);
    }

    @Override
    public void load(JsonElement e) {
        try {
            rgb = e.getAsInt() & 0xFFFFFF;
        } catch (Exception ignored) {
        }
    }

    @Override
    public void reset() {
        set(def);
    }
}
