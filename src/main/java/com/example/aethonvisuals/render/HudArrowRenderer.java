package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

public class HudArrowRenderer {

    private static final double MAX_DISTANCE_SQ = 64.0 * 64.0;
    private static final int MAX_ARROWS = 32;
    private static final int BASE_RADIUS = 36;
    private static final int BASE_WIDTH = 6;
    private static final int BASE_HEIGHT = 5;
    private static final int OUTLINE = 0xFF101216;

    public static void render(DrawContext context) {
        ModConfig config = ModConfig.get();
        if (!config.arrowsEnabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.gameRenderer == null) return;

        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2;

        float radius = BASE_RADIUS * MathHelper.clamp(config.arrowsRadius, 0.4f, 1.5f);
        float size = MathHelper.clamp(config.arrowsSize, 0.5f, 3.0f);

        Vec3d camPos = client.gameRenderer.getCamera().getCameraPos();
        float playerYaw = client.player.getYaw();

        int drawn = 0;
        for (Entity entity : client.world.getEntities()) {
            if (drawn >= MAX_ARROWS) break;
            if (entity == client.player || entity.isSpectator() || !entity.isAlive()) continue;
            if (!(entity instanceof PlayerEntity)) continue;
            if (entity.squaredDistanceTo(camPos.x, camPos.y, camPos.z) > MAX_DISTANCE_SQ) continue;

            double dx = entity.getX() - camPos.x;
            double dz = entity.getZ() - camPos.z;
            float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float rel = MathHelper.wrapDegrees(targetYaw - playerYaw);

            drawArrow(context, cx, cy, rel, radius, size, config.arrowsColor);
            drawn++;
        }
    }

    private static void drawArrow(DrawContext context, int cx, int cy, float relDeg,
                                  float radius, float size, int color) {
        MatrixStack matrices = context.getMatrices();
        float rel = (float) Math.toRadians(relDeg);

        matrices.push();
        matrices.translate(cx + MathHelper.sin(rel) * radius,
                cy - MathHelper.cos(rel) * radius, 0);
        matrices.multiply(new Quaternionf().rotationZ(rel));

        // Тёмная обводка чуть больше, потом стрелка твоего цвета — стиль delta
        drawTriangle(context, (BASE_WIDTH + 3) * size, (BASE_HEIGHT + 3) * size, OUTLINE);
        drawTriangle(context, BASE_WIDTH * size, BASE_HEIGHT * size, color);

        matrices.pop();
    }

    private static void drawTriangle(DrawContext context, float width, float height, int color) {
        int halfW = Math.max(1, Math.round(width / 2.0f));
        int apex = -Math.round(height);
        int base = Math.round(height / 2.0f);

        for (int x = -halfW; x < halfW; x++) {
            float span = MathHelper.clamp(Math.abs(x + 0.5f) / halfW, 0.0f, 1.0f);
            int top = Math.round(apex + (base - apex) * span);
            context.fill(x, top, x + 1, base, color);
        }
    }
}
