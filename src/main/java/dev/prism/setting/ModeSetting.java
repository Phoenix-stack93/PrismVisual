package dev.prism.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ModeSetting extends Setting {
    public final String[] modes;
    private final int def;
    private int index;

    public ModeSetting(String name, String def, String... modes) {
        super(name);
        this.modes = modes;
        int d = 0;
        for (int i = 0; i < modes.length; i++) if (modes[i].equals(def)) d = i;
        this.def = d;
        this.index = d;
    }

    public String get() {
        return modes[index];
    }

    public int index() {
        return index;
    }

    public boolean is(String m) {
        return modes[index].equals(m);
    }

    public void cycle(int dir) {
        index = (index + dir + modes.length) % modes.length;
        changed();
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(modes[index]);
    }

    @Override
    public void load(JsonElement e) {
        try {
            String s = e.getAsString();
            for (int i = 0; i < modes.length; i++) if (modes[i].equals(s)) index = i;
        } catch (Exception ignored) {
        }
    }

    @Override
    public void reset() {
        if (index != def) {
            index = def;
            changed();
        }
    }
}
