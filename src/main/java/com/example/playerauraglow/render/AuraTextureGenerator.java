package com.example.playerauraglow.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public class AuraTextureGenerator {
    public static final Identifier AURA_TEXTURE_ID = Identifier.of("playerauraglow", "textures/aura_gradient.png");
    private static boolean registered = false;

    public static void registerTexture() {
        if (registered) return;

        int size = 64;
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        float center = (size - 1) / 2.0f;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x - center) / center;
                float dy = (y - center) / center;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);

                // Гауссово затухание к краям, без резкого пятна в самом центре
                float alphaFactor = 0.0f;
                if (dist < 1.0f) {
                    float falloff = (float) Math.exp(-3.2f * dist * dist);
                    // Плавное ослабление в самом центре, чтобы акцент был на воздухе вокруг тела
                    float centerMask = MathHelper.clamp(dist * 1.4f, 0.35f, 1.0f);
                    alphaFactor = falloff * centerMask * (1.0f - dist);
                }

                int alpha = MathHelper.clamp((int) (alphaFactor * 255.0f), 0, 255);
                // Формат ABGR в NativeImage: белый цвет с вычисленной прозрачностью
                int abgr = (alpha << 24) | 0x00FFFFFF;
                image.setColorArgb(x, y, abgr);
            }
        }

        NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
        MinecraftClient.getInstance().getTextureManager().registerTexture(AURA_TEXTURE_ID, texture);
        registered = true;
    }
}
