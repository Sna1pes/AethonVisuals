package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.MinecraftClient;

public class NoDelayHandler {

    public static void tick() {
        ModConfig config = ModConfig.get();
        if (!config.noDelayEnabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        client.player.jumpCooldown = 0;
    }
}
