package dev.prism.setting;

import com.google.gson.JsonElement;
import dev.prism.config.ConfigManager;

public abstract class Setting {
    public final String name;

    protected Setting(String name) {
        this.name = name;
    }

    public abstract JsonElement save();

    public abstract void load(JsonElement e);

    public abstract void reset();

    protected void changed() {
        ConfigManager.markDirty();
    }
}
