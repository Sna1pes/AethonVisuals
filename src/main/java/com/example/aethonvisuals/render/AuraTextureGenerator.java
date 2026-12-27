package com.example.aethonvisuals.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public class AuraTextureGenerator {
    public static final Identifier AURA_TEXTURE_ID = Identifier.of("aethonvisuals", "textures/aura_gradient");
    private static boolean registered = false;

    public static void registerTexture() {
        if (registered) return;

        int size = 256;
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        float center = (size - 1) / 2.0f;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x - center) / center;
                float dy = (y - center) / center;

                // Вертикаль растянута: свечение оборачивает силуэт, а не круглый шар
                float d = (float) Math.sqrt(dx * dx + (dy * 0.72) * (dy * 0.72));

                float alpha = 0.0f;
                if (d < 1.0f) {
                    if (d < 0.5f) {
                        // плотное ядро — почти сплошной свет
                        alpha = 1.0f - 0.12f * d;
                    } else {
                        // один мягкий спад к краю
                        float t = (d - 0.5f) / 0.5f;
                        alpha = (float) Math.pow(1.0f - t, 1.7);
                    }
                }

                int a = MathHelper.clamp(Math.round(alpha * 255.0f), 0, 255);
                if (a > 0) {
                    image.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
                }
            }
        }

        NativeImageBackedTexture texture = new NativeImageBackedTexture(() -> "aethonvisuals_aura", image);
        texture.upload();
        MinecraftClient.getInstance().getTextureManager().registerTexture(AURA_TEXTURE_ID, texture);
        registered = true;
    }
}
