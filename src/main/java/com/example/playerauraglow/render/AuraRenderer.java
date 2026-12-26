package com.example.playerauraglow.render;

import com.example.playerauraglow.config.ModConfig;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.List;

public class AuraRenderer {
    private static final double MAX_DISTANCE = 48.0;
    private static final double FADE_START_DISTANCE = 32.0;
    private static final double MAX_DIST_SQ = MAX_DISTANCE * MAX_DISTANCE;

    public static void render(WorldRenderContext context) {
        ModConfig config = ModConfig.get();
        if (!config.enabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;

        List<AbstractClientPlayerEntity> players = client.world.getPlayers();
        if (players.isEmpty()) return;

        AuraTextureGenerator.registerTexture();

        Camera camera = context.camera();
        Vec3d camPos = camera.getPos();
        Frustum frustum = context.frustum();
        float tickDelta = context.tickCounter().getTickDelta(true);

        MatrixStack matrices = context.matrixStack();
        if (matrices == null) return;

        // Настройка состояния рендера (аддитивное свечение с тестом глубины)
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, AuraTextureGenerator.AURA_TEXTURE_ID);
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        boolean hasVertices = false;

        int rgb = config.color;
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;
        float baseStrength = MathHelper.clamp(config.glowStrength, 0.1f, 1.0f);

        Quaternionf cameraRotation = camera.getRotation();

        for (AbstractClientPlayerEntity target : players) {
            // Исключаем себя от первого лица, спектаторов и невидимых игроков
            if (target == client.player && client.options.getPerspective().isFirstPerson()) continue;
            if (target.isSpectator() || target.isInvisible()) continue;

            // Дистанция отсечения
            double distSq = target.squaredDistanceTo(camPos.x, camPos.y, camPos.z);
            if (distSq > MAX_DIST_SQ) continue;

            // Frustum Culling (пропускаем игроков за пределами экрана)
            if (frustum != null && !frustum.isVisible(target.getBoundingBox().expand(0.6))) continue;

            // Уважение к Occlusion / Entity Culling (не рисуем сквозь непрозрачные стены)
            if (!client.player.canSee(target)) continue;

            // Плавное затухание на дальней дистанции (32..48 блоков)
            double dist = Math.sqrt(distSq);
            float distFade = 1.0f;
            if (dist > FADE_START_DISTANCE) {
                distFade = 1.0f - (float) ((dist - FADE_START_DISTANCE) / (MAX_DISTANCE - FADE_START_DISTANCE));
            }

            float finalAlpha = baseStrength * distFade * 0.75f;
            if (finalAlpha <= 0.01f) continue;

            // Интерполированная позиция центра тела игрока
            double x = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - camPos.x;
            double y = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - camPos.y + (target.getHeight() * 0.52);
            double z = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - camPos.z;

            // Смещаем билборд чуть дальше от камеры (на 0.35 блока за спину модели),
            // чтобы тест глубины гарантированно отсекал пиксели на самом теле игрока
            Vec3d toTarget = new Vec3d(x, y, z).normalize();
            double offsetX = x + toTarget.x * 0.35;
            double offsetY = y + toTarget.y * 0.35;
            double offsetZ = z + toTarget.z * 0.35;

            matrices.push();
            matrices.translate(offsetX, offsetY, offsetZ);
            matrices.multiply(cameraRotation);

            float width = 1.35f + (baseStrength * 0.35f);
            float height = 1.85f + (baseStrength * 0.45f);
            Matrix4f matrix = matrices.peek().getPositionMatrix();

            buffer.vertex(matrix, -width, -height, 0.0f).texture(0.0f, 1.0f).color(r, g, b, finalAlpha);
            buffer.vertex(matrix, -width, height, 0.0f).texture(0.0f, 0.0f).color(r, g, b, finalAlpha);
            buffer.vertex(matrix, width, height, 0.0f).texture(1.0f, 0.0f).color(r, g, b, finalAlpha);
            buffer.vertex(matrix, width, -height, 0.0f).texture(1.0f, 1.0f).color(r, g, b, finalAlpha);

            matrices.pop();
            hasVertices = true;
        }

        if (hasVertices) {
            BufferRenderer.drawWithGlobalProgram(buffer.end());
        }

        // Обязательное восстановление состояния OpenGL для совместимости с Sodium/Iris
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
