package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

public class ChinaHatRenderer {

    private static final int SEGMENTS = 14;

    public static void render(Entity entity, MatrixStack matrices, VertexConsumerProvider consumers) {
        ModConfig config = ModConfig.get();
        if (!config.chinaHatEnabled) return;
        if (!(entity instanceof LivingEntity) || entity.isSpectator() || !entity.isAlive()) return;

        RenderLayer layer = debugLayer();
        if (layer == null) return;

        float r = (config.chinaHatColor >> 16 & 0xFF) / 255.0f;
        float g = (config.chinaHatColor >> 8 & 0xFF) / 255.0f;
        float b = (config.chinaHatColor & 0xFF) / 255.0f;
        float a = 0.9f;

        VertexConsumer buffer = consumers.getBuffer(layer);

        float top = entity.getHeight();
        float baseY = 0.06f;
        float apexY = 0.75f;
        float radius = 0.34f;

        matrices.push();
        matrices.translate(0, top, 0);
        MatrixStack.Entry entry = matrices.peek();

        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = Math.PI * 2 * i / SEGMENTS;
            double a1 = Math.PI * 2 * (i + 1) / SEGMENTS;
            float x0 = (float) Math.cos(a0) * radius;
            float z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;

            // внешний конус
            vertex(buffer, entry, 0, apexY, 0, r, g, b, a);
            vertex(buffer, entry, x0, baseY, z0, r, g, b, a);
            vertex(buffer, entry, x1, baseY, z1, r, g, b, a);
            vertex(buffer, entry, x1, baseY, z1, r, g, b, a);

            // обратная сторона, чтобы конус не просвечивал
            vertex(buffer, entry, 0, apexY, 0, r, g, b, a);
            vertex(buffer, entry, x1, baseY, z1, r, g, b, a);
            vertex(buffer, entry, x0, baseY, z0, r, g, b, a);
            vertex(buffer, entry, x0, baseY, z0, r, g, b, a);
        }
        matrices.pop();
    }

    private static RenderLayer debugLayer() {
        try {
            // method_49047 — intermediary имя слоя debug filled box
            return (RenderLayer) RenderLayer.class.getMethod("method_49047").invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void vertex(VertexConsumer buffer, MatrixStack.Entry entry,
                               float x, float y, float z, float r, float g, float b, float a) {
        buffer.vertex(entry.getPositionMatrix(), x, y, z).color(r, g, b, a);
    }
}
