package com.example.playerauraglow.client;

import com.example.playerauraglow.config.ModConfig;
import com.example.playerauraglow.gui.AuraSettingsScreen;
import com.example.playerauraglow.render.AuraRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class PlayerAuraGlowClient implements ClientModInitializer {
    private static KeyBinding openMenuKey;

    @Override
    public void onInitializeClient() {
        ModConfig.load();

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.playerauraglow.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_N,
                "category.playerauraglow"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new AuraSettingsScreen());
                }
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(AuraRenderer::render);
    }
}
