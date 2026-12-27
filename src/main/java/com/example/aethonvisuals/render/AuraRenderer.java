package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AuraRenderer {
    private static final double MAX_DISTANCE = 48.0;
    private static final double FADE_START_DISTANCE = 32.0;
    private static final double MAX_DIST_SQ = MAX_DISTANCE * MAX_DISTANCE;
    private static final int SEGMENTS = 32;
    private static final int PASSES = 6;

    // Слои ореола: от внешнего мягкого тумана к яркому ядру.
    // Радиус каждого слоя в долях базового и его доля прозрачности.
    private static final float[] PASS_RADII = {2.00f, 1.65f, 1.35f, 1.10f, 0.88f, 0.70f};
    private static final float[] PASS_ALPHA = {0.16f, 0.22f, 0.30f, 0.42f, 0.58f, 0.80f};

    public static void render(WorldRenderContext context) {
        ModConfig config = ModConfig.get();
        if (!config.enabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;

        AuraTextureGenerator.registerTexture();

        List<AbstractClientPlayerEntity> worldPlayers = client.world.getPlayers();
        if (worldPlayers.isEmpty()) return;

        Camera camera = client.gameRenderer.getCamera();
        Vec3d camPos = camera.getCameraPos();
        float tickDelta = client.getRenderTickCounter().getTickProgress(true);

        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        // Фильтр по дистанции, потом сортировка от ближних к дальним, потом лимит
        List<AbstractClientPlayerEntity> visible = new ArrayList<>();
        for (AbstractClientPlayerEntity target : worldPlayers) {
            if (target == client.player && client.options.getPerspective().isFirstPerson()) continue;
            if (target.isSpectator() || target.isInvisible()) continue;
            if (target.squaredDistanceTo(camPos.x, camPos.y, camPos.z) > MAX_DIST_SQ) continue;
            if (!client.player.canSee(target)) continue;
            visible.add(target);
        }
        if (visible.isEmpty()) return;

        visible.sort(Comparator.comparingDouble(p -> p.squaredDistanceTo(camPos.x, camPos.y, camPos.z)));

        int limit = Math.max(0, config.maxVisiblePlayers);
        if (limit > 0 && visible.size() > limit) {
            visible = visible.subList(0, limit);
        }

        VertexConsumer buffer = consumers.getBuffer(RenderLayers.entityTranslucent(AuraTextureGenerator.AURA_TEXTURE_ID));

        int baseColor = config.color & 0xFFFFFF;
        float baseStrength = MathHelper.clamp(config.glowStrength, 0.1f, 1.0f);

        Quaternionf cameraRotation = camera.getRotation();

        // Время для анимации — от реальных часов, скорость одинакова на любом FPS
        float time = (System.currentTimeMillis() % 1000000L) / 1000.0f;

        for (AbstractClientPlayerEntity target : visible) {
            double distSq = target.squaredDistanceTo(camPos.x, camPos.y, camPos.z);
            double dist = Math.sqrt(distSq);
            float distFade = 1.0f;
            if (dist > FADE_START_DISTANCE) {
                distFade = 1.0f - (float) ((dist - FADE_START_DISTANCE) / (MAX_DISTANCE - FADE_START_DISTANCE));
            }

            // Цвет: базовый, а при низком HP — мигает красным
            int rgb = baseColor;
            if (config.lowHpBlinkEnabled
                    && target.getMaxHealth() > 0
                    && target.getHealth() / target.getMaxHealth() < config.lowHealthThreshold) {
                float phase = time * MathHelper.clamp(config.blinkSpeed, 0.5f, 10.0f);
                // Мягкая, но отчётливая пульсация: cos^2 даёт плавные края и яркую середину
                float blend = 0.5f - 0.5f * MathHelper.cos(phase * (float) Math.PI * 2.0f);
                blend *= blend;
                rgb = blendToRed(baseColor, blend);
            }

            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;

            // Микропульсация яркости поверх слоёв
            float pulse = 0.92f + 0.08f * MathHelper.sin(time * 2.1f);
            float finalAlpha = baseStrength * distFade * pulse;
            if (finalAlpha <= 0.01f) continue;
            int alphaInt = MathHelper.clamp((int) (finalAlpha * 255.0f), 0, 255);

            double x = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - camPos.x;
            double y = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - camPos.y + (target.getHeight() * 0.52);
            double z = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - camPos.z;

            double lenSq = x * x + y * y + z * z;
            double toX = 0.0, toY = 0.0, toZ = 0.0;
            if (lenSq > 1.0E-5) {
                double len = Math.sqrt(lenSq);
                toX = x / len * 0.35;
                toY = y / len * 0.35;
                toZ = z / len * 0.35;
            }

            double offsetX = x + toX;
            double offsetY = y + toY;
            double offsetZ = z + toZ;

            matrices.push();
            matrices.translate(offsetX, offsetY, offsetZ);
            matrices.multiply(cameraRotation);

            // «Дыхание»: медленное увеличение и уменьшение ореола
            float scale = (0.85f + baseStrength * 0.55f) * (1.0f + 0.05f * MathHelper.sin(time * 1.3f));
            for (int pass = 0; pass < PASSES; pass++) {
                float radius = PASS_RADII[pass] * scale;
                int passAlpha = MathHelper.clamp((int) (alphaInt * PASS_ALPHA[pass]), 0, 255);
                drawCircle(buffer, matrices.peek().getPositionMatrix(), radius, r, g, b, passAlpha);
            }

            matrices.pop();
        }
    }

    // Смешивает базовый цвет с красным: blend = 0 — исходный цвет, blend = 1 — чистый красный
    private static int blendToRed(int baseColor, float blend) {
        int r0 = (baseColor >> 16) & 0xFF;
        int g0 = (baseColor >> 8) & 0xFF;
        int b0 = baseColor & 0xFF;
        int r = (int) (r0 + (0xFF - r0) * blend);
        int g = (int) (g0 * (1 - blend) + 0x32 * blend);
        int b = (int) (b0 * (1 - blend) + 0x32 * blend);
        return (r << 16) | (g << 8) | b;
    }

    private static void drawCircle(VertexConsumer buffer, Matrix4f matrix, float radius, int r, int g, int b, int a) {
        for (int i = 0; i < SEGMENTS; i++) {
            float ang0 = (float) (i * Math.PI * 2.0 / SEGMENTS);
            float ang1 = (float) ((i + 1) * Math.PI * 2.0 / SEGMENTS);

            float cos0 = MathHelper.cos(ang0);
            float sin0 = MathHelper.sin(ang0);
            float cos1 = MathHelper.cos(ang1);
            float sin1 = MathHelper.sin(ang1);

            float u0 = 0.5f + 0.5f * cos0;
            float v0 = 0.5f - 0.5f * sin0;
            float u1 = 0.5f + 0.5f * cos1;
            float v1 = 0.5f - 0.5f * sin1;

            float ax = radius * cos0;
            float ay = radius * sin0;
            float bx = radius * cos1;
            float by = radius * sin1;

            buffer.vertex(matrix, 0.0f, 0.0f, 0.0f)
                    .color(r, g, b, a)
                    .texture(0.5f, 0.5f)
                    .overlay(OverlayTexture.DEFAULT_UV)
                    .light(0xF000F0)
                    .normal(0.0f, 0.0f, 1.0f);
            vertex(buffer, matrix, bx, by, u1, v1, r, g, b, a);
            vertex(buffer, matrix, ax, ay, u0, v0, r, g, b, a);
            buffer.vertex(matrix, 0.0f, 0.0f, 0.0f)
                    .color(r, g, b, a)
                    .texture(0.5f, 0.5f)
                    .overlay(OverlayTexture.DEFAULT_UV)
                    .light(0xF000F0)
                    .normal(0.0f, 0.0f, 1.0f);
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, float u, float v, int r, int g, int b, int a) {
        buffer.vertex(matrix, x, y, 0.0f)
                .color(r, g, b, a)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(0xF000F0)
                .normal(0.0f, 0.0f, 1.0f);
    }
}
