package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import org.joml.Matrix4f;

public class AuraRenderer {

    private static final double MARGIN = 0.35;   // насколько бокс больше игрока
    private static final double MAX_DIST_SQ = 64.0 * 64.0;

    public static void render(WorldRenderContext ctx) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.enabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;

        MatrixStack matrices = ctx.matrixStack();
        if (matrices == null) return;
        var consumers = ctx.consumers();
        if (consumers == null) return;

        Matrix4f mat = matrices.peek().getPositionMatrix();
        float glow = clampF(cfg.glowStrength, 0.1f, 1.0f);
        int alpha = (int) (255.0f * glow * 0.35f);
        if (alpha <= 0) return;

        for (Entity e : client.world.getEntities()) {
            if (!(e instanceof PlayerEntity p)) continue;
            if (p == client.player) continue;
            if (p.isInvisible()) continue;
            if (p.squaredDistanceTo(client.player) > MAX_DIST_SQ) continue;

            // Цвет ореола + красное мигание при низком HP
            int rgb = cfg.color & 0xFFFFFF;
            if (cfg.lowHpBlinkEnabled && p.getMaxHealth() > 0
                    && p.getHealth() / p.getMaxHealth() < cfg.lowHealthThreshold) {
                float t = (float) (System.currentTimeMillis() % 1000000L) / 1000f;
                float blend = 0.5f + 0.5f * (float) Math.sin(t * Math.PI * 2.0 * cfg.blinkSpeed);
                rgb = blendToRed(rgb, blend);
            }

            Box box = p.getBoundingBox().expand(MARGIN);
            int argb = (0xFF << 24) | rgb;
            drawFilledBox(consumers.getBuffer(RenderLayer.getDebugFilledBox()), mat, box, argb);
        }
    }

    private static int blendToRed(int rgb, float blend) {
        int r0 = (rgb >> 16) & 0xFF;
        int g0 = (rgb >> 8) & 0xFF;
        int b0 = rgb & 0xFF;
        int r = (int) (r0 + (0xFF - r0) * blend);
        int g = (int) (g0 * (1 - blend) + 0x32 * blend);
        int b = (int) (b0 * (1 - blend) + 0x32 * blend);
        return (r << 16) | (g << 8) | b;
    }

    private static void drawFilledBox(VertexConsumer vc, Matrix4f mat, Box box, int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int a = (argb >> 24) & 0xFF;

        double x0 = box.minX, y0 = box.minY, z0 = box.minZ;
        double x1 = box.maxX, y1 = box.maxY, z1 = box.maxZ;

        // 6 граней, каждая грань рисуется в обе стороны — бокс виден со всех ракурсов
        quad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a); // низ
        quad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, r, g, b, a);
        quad(vc, mat, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, r, g, b, a); // верх
        quad(vc, mat, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a);
        quad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, r, g, b, a); // север
        quad(vc, mat, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0, r, g, b, a);
        quad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a); // юг
        quad(vc, mat, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, r, g, b, a);
        quad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a); // запад
        quad(vc, mat, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, r, g, b, a);
        quad(vc, mat, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, r, g, b, a); // восток
        quad(vc, mat, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0, r, g, b, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat,
                             double ax, double ay, double az,
                             double bx, double by, double bz,
                             double cx, double cy, double cz,
                             double dx, double dy, double dz,
                             int r, int g, int b, int a) {
        vc.vertex(mat, (float) ax, (float) ay, (float) az).color(r, g, b, a);
        vc.vertex(mat, (float) bx, (float) by, (float) bz).color(r, g, b, a);
        vc.vertex(mat, (float) cx, (float) cy, (float) cz).color(r, g, b, a);
        vc.vertex(mat, (float) ax, (float) ay, (float) az).color(r, g, b, a);
        vc.vertex(mat, (float) cx, (float) cy, (float) cz).color(r, g, b, a);
        vc.vertex(mat, (float) dx, (float) dy, (float) dz).color(r, g, b, a);
    }

    private static float clampF(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
