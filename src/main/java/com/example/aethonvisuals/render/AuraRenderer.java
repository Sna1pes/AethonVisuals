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
    private static final int SEGMENTS = 24;

    // Ядро светлее цвета к белому — «горячая» середина, как на референсе
    private static final float CORE_WHITEN = 0.40f;
    private static final float OUTER_ALPHA = 0.45f;
    private static final float OUTER_SCALE = 1.35f;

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
        float time = (System.currentTimeMillis() % 1000000L) / 1000.0f;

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
                float phase = time * MathHelper.clamp(config.blinkSpeed, 0.5f, 10.0f);
                float blend = 0.5f - 0.5f * MathHelper.cos(phase * (float) Math.PI * 2.0f);
                blend *= blend;
                rgb = blendToRed(baseColor, blend);
            }

            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;

            int rCore = (int) (r + (255 - r) * CORE_WHITEN);
            int gCore = (int) (g + (255 - g) * CORE_WHITEN);
            int bCore = (int) (b + (255 - b) * CORE_WHITEN);

            int alphaInt = MathHelper.clamp((int) (baseStrength * distFade * 255.0f), 0, 255);
            if (alphaInt <= 2) continue;

            double x = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - camPos.x;
            double y = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - camPos.y + (target.getHeight() * 0.50);
            double z = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - camPos.z;

            // Лёгкий сдвиг к камере, чтобы ореол не резался об модель — но без «воздуха» вокруг
            double lenSq = x * x + y * y + z * z;
            if (lenSq > 1.0E-5) {
                double len = Math.sqrt(lenSq);
                double k = 0.18 / len;
                x += x * k;
                y += y * k;
                z += z * k;
            }

            matrices.push();
            matrices.translate(x, y, z);
            matrices.multiply(cameraRotation);

            // Размер: силуэт игрока примерно 0.9 в ширину и 1.8 в высоту
            float breath = 1.0f + 0.04f * MathHelper.sin(time * 1.3f);
            float s = (0.85f + baseStrength * 0.55f) * breath;

            float coreHW = 0.95f * s;
            float coreHH = 1.60f * s;
            float outerHW = coreHW * OUTER_SCALE;
            float outerHH = coreHH * OUTER_SCALE;

            int outerAlpha = MathHelper.clamp((int) (alphaInt * OUTER_ALPHA), 0, 255);
            Matrix4f matrix = matrices.peek().getPositionMatrix();

            // Внешний мягкий спад, затем плотное яркое ядро
            drawGlow(buffer, matrix, outerHW, outerHH, r, g, b, outerAlpha, 0.0f);
            drawGlow(buffer, matrix, coreHW, coreHH, rCore, gCore, bCore, alphaInt, 0.30f);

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

    // Эллиптический веер: центр — белёсое ядро, кольцо — цвет, альфу умножает текстура
    private static void drawGlow(VertexConsumer buffer, Matrix4f matrix,
                                 float halfW, float halfH, int r, int g, int b, int a, float centerWhiten) {
        int cr = (int) (r + (255 - r) * centerWhiten);
        int cg = (int) (g + (255 - g) * centerWhiten);
        int cb = (int) (b + (255 - b) * centerWhiten);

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

            float ax = halfW * cos0;
            float ay = halfH * sin0;
            float bx = halfW * cos1;
            float by = halfH * sin1;

            buffer.vertex(matrix, 0.0f, 0.0f, 0.0f)
                    .color(cr, cg, cb, a)
                    .texture(0.5f, 0.5f)
                    .overlay(OverlayTexture.DEFAULT_UV)
                    .light(0xF000F0)
                    .normal(0.0f, 0.0f, 1.0f);
            vertex(buffer, matrix, bx, by, u1, v1, r, g, b, a);
            vertex(buffer, matrix, ax, ay, u0, v0, r, g, b, a);
            buffer.vertex(matrix, 0.0f, 0.0f, 0.0f)
                    .color(cr, cg, cb, a)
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
