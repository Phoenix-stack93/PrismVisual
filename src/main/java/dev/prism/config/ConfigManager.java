package dev.prism.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.prism.module.Feature;
import dev.prism.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Хранит настройки в .minecraft/config/prismvisuals/profiles/<профиль>.json */
public final class ConfigManager {
    private static final Logger LOG = LoggerFactory.getLogger("PrismVisuals");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path dir;
    private static String profile = "default";
    private static boolean dirty;
    private static boolean loading;
    private static long lastSave;

    private ConfigManager() {
    }

    public static String profile() {
        return profile;
    }

    public static void markDirty() {
        if (!loading) dirty = true;
    }

    public static void load() {
        dir = FabricLoader.getInstance().getConfigDir().resolve("prismvisuals");
        try {
            Files.createDirectories(dir.resolve("profiles"));
            Path state = dir.resolve("profile.txt");
            if (Files.exists(state)) {
                String p = Files.readString(state, StandardCharsets.UTF_8).trim();
                if (!p.isEmpty()) profile = p;
            }
        } catch (IOException e) {
            LOG.warn("Cannot prepare config dir", e);
        }
        loadProfile(profile);
    }

    private static Path file(String name) {
        return dir.resolve("profiles").resolve(name + ".json");
    }

    public static void loadProfile(String name) {
        profile = name;
        Path f = file(name);
        loading = true;
        try {
            if (Files.exists(f)) {
                JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
                for (Feature m : ModuleManager.ALL) {
                    if (mods.has(m.name) && mods.get(m.name).isJsonObject()) m.load(mods.getAsJsonObject(m.name));
                }
            }
        } catch (Exception e) {
            LOG.warn("Cannot read profile {}, using defaults", name, e);
        } finally {
            loading = false;
        }
        saveNow();
    }

    public static void tick() {
        if (dirty && System.currentTimeMillis() - lastSave > 2000) saveNow();
    }

    public static void saveNow() {
        if (dir == null) return;
        dirty = false;
        lastSave = System.currentTimeMillis();
        try {
            JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            JsonObject mods = new JsonObject();
            for (Feature m : ModuleManager.ALL) mods.add(m.name, m.save());
            root.add("modules", mods);
            Files.createDirectories(dir.resolve("profiles"));
            Files.writeString(file(profile), GSON.toJson(root), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve("profile.txt"), profile, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("Cannot save config", e);
        }
    }
}
