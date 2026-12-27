package com.example.aethonvisuals.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public class AuraTextureGenerator {
    public static final Identifier AURA_TEXTURE_ID = Identifier.of("aethonvisuals", "textures/aura_gradient");
    private static boolean registered = false;

    public static void registerTexture() {
        if (registered) return;

        // Сплошная белая текстура: весь градиент задаётся цветами вершин колец,
        // поэтому сэмплер не влияет на картинку - блоков и мерцания больше нет.
        int size = 8;
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                image.setColorArgb(x, y, 0xFFFFFFFF);
            }
        }

        NativeImageBackedTexture texture = new NativeImageBackedTexture(() -> "aethonvisuals_aura", image);
        texture.upload();
        MinecraftClient.getInstance().getTextureManager().registerTexture(AURA_TEXTURE_ID, texture);
        registered = true;
    }
}
