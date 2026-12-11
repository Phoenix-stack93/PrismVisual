package dev.prism.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumSetting extends Setting {
    public final double min, max, step;
    private final double def;
    private double value;
    public float shown = Float.NaN;

    public NumSetting(String name, double def, double min, double max, double step) {
        super(name);
        this.def = def;
        this.value = def;
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public double get() {
        return value;
    }

    public float f() {
        return (float) value;
    }

    public int i() {
        return (int) Math.round(value);
    }

    public void set(double v) {
        if (step > 0) v = Math.round(v / step) * step;
        v = Math.max(min, Math.min(max, v));
        if (v != value) {
            value = v;
            changed();
        }
    }

    public String display() {
        if (step >= 1) return Integer.toString((int) Math.round(value));
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(value);
    }

    @Override
    public void load(JsonElement e) {
        try {
            value = Math.max(min, Math.min(max, e.getAsDouble()));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void reset() {
        set(def);
    }
}
