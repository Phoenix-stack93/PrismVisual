package dev.prism.module;

import dev.prism.module.impl.CoordsFeature;
import dev.prism.module.impl.FpsFeature;
import dev.prism.module.impl.InterfaceFeature;
import dev.prism.module.impl.KillEffectsFeature;
import dev.prism.module.impl.TargetEspFeature;
import dev.prism.module.impl.ModuleListFeature;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    public static final List<Feature> ALL = new ArrayList<>();
    public static InterfaceFeature INTERFACE;
    /** Увеличивается при включении/выключении модулей (для кэшей). */
    public static int version = 0;

    private ModuleManager() {
    }

    public static void init() {
        if (!ALL.isEmpty()) return;
        INTERFACE = register(new InterfaceFeature());
        register(new KillEffectsFeature());
        register(new TargetEspFeature());
        register(new FpsFeature());
        register(new CoordsFeature());
        register(new ModuleListFeature());
    }

    private static <T extends Feature> T register(T f) {
        ALL.add(f);
        return f;
    }

    public static Feature byName(String name) {
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).name.equals(name)) return ALL.get(i);
        return null;
    }

    public static void resetAll() {
        for (int i = 0; i < ALL.size(); i++) ALL.get(i).reset();
    }
}
