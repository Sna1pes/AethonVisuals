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
    private static final int RINGS = 10;

    // Форма свечения: внешний край ореола (полуширина и полувысота в блоках).
    // Свет самый яркий у центра и плавно тухнет к этому краю.
    private static final float HALF_W = 1.05f;
    private static final float HALF_H = 1.55f;
    private static final float CORE_WHITEN = 0.45f;   // насколько ядро белёсое
    private static final float CAMERA_OFFSET = 0.30f; // сдвиг к камере, чтобы свет лежал на теле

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

        // Проверку canSee убрали намеренно: из-за неё аура пропадала и появлялась на поворотах.
        List<AbstractClientPlayerEntity> visible = new ArrayList<>();
        for (AbstractClientPlayerEntity target : worldPlayers) {
            if (target == client.player && client.options.getPerspective().isFirstPerson()) continue;
            if (target.isSpectator() || target.isInvisible()) continue;
            if (target.squaredDistanceTo(camPos.x, camPos.y, camPos.z) > MAX_DIST_SQ) continue;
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

        for (AbstractClientPlayerEntity target : visible) {
            double distSq = target.squaredDistanceTo(camPos.x, camPos.y, camPos.z);
            double dist = Math.sqrt(distSq);
            float distFade = 1.0f;
            if (dist > FADE_START_DISTANCE) {
                distFade = 1.0f - (float) ((dist - FADE_START_DISTANCE) / (MAX_DISTANCE - FADE_START_DISTANCE));
            }

            int rgb = baseColor;
            if (config.lowHpBlinkEnabled
                    && target.getMaxHealth() > 0
                    && target.getHealth() / target.getMaxHealth() < config.lowHealthThreshold) {
                float phase = (System.currentTimeMillis() % 1000000L) / 1000.0f
                        * MathHelper.clamp(config.blinkSpeed, 0.5f, 10.0f);
                float blend = 0.5f - 0.5f * MathHelper.cos(phase * (float) Math.PI * 2.0f);
                blend *= blend;
                rgb = blendToRed(baseColor, blend);
            }

            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;

            int alphaInt = MathHelper.clamp((int) (baseStrength * distFade * 255.0f), 0, 255);
            if (alphaInt <= 2) continue;

            double x = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - camPos.x;
            double y = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - camPos.y + (target.getHeight() * 0.50);
            double z = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - camPos.z;

            // Сдвиг к камере - свет "сидит" на теле и не отрезается моделью по бокам
            double lenSq = x * x + y * y + z * z;
            if (lenSq > 1.0E-5) {
                double len = Math.sqrt(lenSq);
                double k = CAMERA_OFFSET / len;
                x += x * k;
                y += y * k;
                z += z * k;
            }

            matrices.push();
            matrices.translate(x, y, z);
            matrices.multiply(cameraRotation);

            float s = 0.85f + baseStrength * 0.55f;
            float wOut = HALF_W * s;
            float hOut = HALF_H * s;

            // Кольца от центра к краю: цвет всегда базовый, ядро - белёсее,
            // альфа плавно тухнет (1-t)^2. Никаких пульсаций - свечение стабильное.
            for (int k = 0; k < RINGS; k++) {
                float t0 = k / (float) RINGS;
                float t1 = (k + 1) / (float) RINGS;

                float w0 = wOut * t0;
                float h0 = hOut * t0;
                float w1 = wOut * t1;
                float h1 = hOut * t1;

                int a0 = MathHelper.clamp((int) (alphaInt * (1.0f - t0) * (1.0f - t0)), 0, 255);
                int a1 = MathHelper.clamp((int) (alphaInt * (1.0f - t1) * (1.0f - t1)), 0, 255);

                int wIn0 = (int) (r + (255 - r) * CORE_WHITEN * (1.0f - t0));
                int gIn0 = (int) (g + (255 - g) * CORE_WHITEN * (1.0f - t0));
                int bIn0 = (int) (b + (255 - b) * CORE_WHITEN * (1.0f - t0));
                int wIn1 = (int) (r + (255 - r) * CORE_WHITEN * (1.0f - t1));
                int gIn1 = (int) (g + (255 - g) * CORE_WHITEN * (1.0f - t1));
                int bIn1 = (int) (b + (255 - b) * CORE_WHITEN * (1.0f - t1));

                drawRing(buffer, matrices.peek().getPositionMatrix(),
                        w0, h0, w1, h1,
                        wIn0, gIn0, bIn0, a0,
                        wIn1, gIn1, bIn1, a1);
            }

            matrices.pop();
        }
    }

    // Смешивает базовый цвет с красным: blend = 0 - исходный цвет, blend = 1 - чистый красный
    private static int blendToRed(int baseColor, float blend) {
        int r0 = (baseColor >> 16) & 0xFF;
        int g0 = (baseColor >> 8) & 0xFF;
        int b0 = baseColor & 0xFF;
        int r = (int) (r0 + (0xFF - r0) * blend);
        int g = (int) (g0 * (1 - blend) + 0x32 * blend);
        int b = (int) (b0 * (1 - blend) + 0x32 * blend);
        return (r << 16) | (g << 8) | b;
    }

    // Кольцо-четырёхугольник между двумя эллипсами: внутренние вершины ярче, внешние тусклее.
    // Текстура сплошная белая, поэтому UV-координаты не влияют на картинку.
    private static void drawRing(VertexConsumer buffer, Matrix4f matrix,
                                 float wIn, float hIn, float wOut, float hOut,
                                 int rIn, int gIn, int bIn, int aIn,
                                 int rOut, int gOut, int bOut, int aOut) {
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / SEGMENTS);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / SEGMENTS);

            float c0 = MathHelper.cos(a0);
            float s0 = MathHelper.sin(a0);
            float c1 = MathHelper.cos(a1);
            float s1 = MathHelper.sin(a1);

            float x0i = wIn * c0;
            float y0i = hIn * s0;
            float x1i = wIn * c1;
            float y1i = hIn * s1;
            float x0o = wOut * c0;
            float y0o = hOut * s0;
            float x1o = wOut * c1;
            float y1o = hOut * s1;

            // Треугольник 1: inner0, outer0, outer1
            vertex(buffer, matrix, x0i, y0i, rIn, gIn, bIn, aIn);
            vertex(buffer, matrix, x0o, y0o, rOut, gOut, bOut, aOut);
            vertex(buffer, matrix, x1o, y1o, rOut, gOut, bOut, aOut);
            // Треугольник 2: inner0, outer1, inner1
            vertex(buffer, matrix, x0i, y0i, rIn, gIn, bIn, aIn);
            vertex(buffer, matrix, x1o, y1o, rOut, gOut, bOut, aOut);
            vertex(buffer, matrix, x1i, y1i, rIn, gIn, bIn, aIn);
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, int r, int g, int b, int a) {
        buffer.vertex(matrix, x, y, 0.0f)
                .color(r, g, b, a)
                .texture(0.5f, 0.5f)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(0xF000F0)
                .normal(0.0f, 0.0f, 1.0f);
    }
}
