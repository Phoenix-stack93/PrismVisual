package dev.prism;

import com.mojang.blaze3d.platform.InputConstants;
import dev.prism.config.ConfigManager;
import dev.prism.hud.HudRenderer;
import dev.prism.module.ModuleManager;
import dev.prism.ui.ClickGuiScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class PrismClient implements ClientModInitializer {
    public static final String ID = "prismvisuals";
    public static KeyMapping OPEN_KEY;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
        OPEN_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.prismvisuals.open_menu",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category));

        ModuleManager.init();
        ConfigManager.load();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_KEY.consumeClick()) {
                if (client.screen == null) client.setScreen(new ClickGuiScreen());
            }
            ConfigManager.tick();
        });

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(ID, "hud"),
                (graphics, tickCounter) -> HudRenderer.render(graphics));

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigManager.saveNow());
    }
}
