package com.example.aethonvisuals.client;

import com.example.aethonvisuals.config.ModConfig;
import com.example.aethonvisuals.gui.AethonMenuScreen;
import com.example.aethonvisuals.render.EntityBoxRenderer;
import com.example.aethonvisuals.render.FullBrightHandler;
import com.example.aethonvisuals.render.HudArrowRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class AethonVisualsClient implements ClientModInitializer {
    private static KeyBinding menuKey;

    @Override
    public void onInitializeClient() {
        ModConfig.load();

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aethonvisuals.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_N,
                KeyBinding.Category.create(Identifier.of("aethonvisuals", "main"))
        ));

        // Рамки вокруг сущностей — рисуем в мире после сущностей
        WorldRenderEvents.AFTER_ENTITIES.register(EntityBoxRenderer::render);

        // Стрелки на HUD — поверх всего интерфейса
        HudElementRegistry.addLast(
                Identifier.of("aethonvisuals", "player_arrows"),
                (context, tickCounter) -> HudArrowRenderer.render(context)
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            FullBrightHandler.tick();
            while (menuKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new AethonMenuScreen(null));
                }
            }
        });
    }
}
