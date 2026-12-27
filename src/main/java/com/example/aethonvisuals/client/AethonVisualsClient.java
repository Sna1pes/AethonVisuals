package com.example.aethonvisuals.client;

import com.example.aethonvisuals.config.ModConfig;
import com.example.aethonvisuals.gui.AuraSettingsScreen;
import com.example.aethonvisuals.render.AuraRenderer;
import com.example.aethonvisuals.render.AuraTextureGenerator;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class AethonVisualsClient implements ClientModInitializer {
    private static KeyBinding openMenuKey;

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        AuraTextureGenerator.registerTexture();

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aethonvisuals.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_N,
                KeyBinding.Category.MISC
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
