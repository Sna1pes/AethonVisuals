package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;

public class FullBrightHandler {
    private static final double FULLBRIGHT_GAMMA = 16.0;
    private static boolean applied = false;
    private static double previous = -1.0;

    // Вызывается каждый клиентский тик: применяет яркость при включении,
    // возвращает твою прежнюю настройку при выключении
    public static void tick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.options == null) return;

        SimpleOption<Double> gamma = client.options.getGamma();
        boolean on = ModConfig.get().fullBrightEnabled;

        if (on) {
            if (!applied) {
                previous = gamma.getValue();
                applied = true;
            }
            if (gamma.getValue() < FULLBRIGHT_GAMMA) {
                gamma.setValue(FULLBRIGHT_GAMMA);
            }
        } else if (applied) {
            gamma.setValue(previous < 0.0 ? 1.0 : previous);
            applied = false;
        }
    }
}
