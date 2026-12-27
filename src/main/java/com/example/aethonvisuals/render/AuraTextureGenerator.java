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
                float dist = (float) Math.sqrt(dx * dx + dy * dy);

                float alphaFactor = 0.0f;
                if (dist < 1.0f) {
                    float falloff = (float) Math.exp(-4.5f * dist * dist);
                    float edgeFade = 1.0f - dist;
                    alphaFactor = falloff * edgeFade;
                }

                int alpha = MathHelper.clamp((int) (alphaFactor * 255.0f), 0, 255);
                int abgr = (alpha << 24) | 0x00FFFFFF;
                image.setColorArgb(x, y, abgr);
            }
        }

        NativeImageBackedTexture texture = new NativeImageBackedTexture(() -> "aethonvisuals_aura", image);
        MinecraftClient.getInstance().getTextureManager().registerTexture(AURA_TEXTURE_ID, texture);
        registered = true;
    }
}
