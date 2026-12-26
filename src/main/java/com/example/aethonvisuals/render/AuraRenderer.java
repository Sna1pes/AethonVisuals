package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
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
        float tickDelta = client.getRenderTickCounter().getTickDelta(true);

        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        VertexConsumer buffer = consumers.getBuffer(RenderLayer.getEntityTranslucentEmissive(AuraTextureGenerator.AURA_TEXTURE_ID));

        int rgb = config.color;
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        float baseStrength = MathHelper.clamp(config.glowStrength, 0.1f, 1.0f);

        Quaternionf cameraRotation = camera.getRotation();

        for (AbstractClientPlayerEntity target : players) {
            if (target == client.player && client.options.getPerspective().isFirstPerson()) continue;
            if (target.isSpectator() || target.isInvisible()) continue;

            double distSq = target.squaredDistanceTo(camPos.x, camPos.y, camPos.z);
            if (distSq > MAX_DIST_SQ) continue;

            if (frustum != null && !frustum.isVisible(target.getBoundingBox().expand(0.6))) continue;
            if (!client.player.canSee(target)) continue;

            double dist = Math.sqrt(distSq);
            float distFade = 1.0f;
            if (dist > FADE_START_DISTANCE) {
                distFade = 1.0f - (float) ((dist - FADE_START_DISTANCE) / (MAX_DISTANCE - FADE_START_DISTANCE));
            }

            float finalAlpha = baseStrength * distFade * 0.75f;
            if (finalAlpha <= 0.01f) continue;
            int alphaInt = MathHelper.clamp((int) (finalAlpha * 255.0f), 0, 255);

            double x = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - camPos.x;
            double y = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - camPos.y + (target.getHeight() * 0.52);
            double z = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - camPos.z;

            Vec3d toTarget = new Vec3d(x, y, z);
            if (toTarget.lengthSquared() > 1.0E-5) {
                toTarget = toTarget.normalize();
            }

            double offsetX = x + toTarget.x * 0.35;
            double offsetY = y + toTarget.y * 0.35;
            double offsetZ = z + toTarget.z * 0.35;

            matrices.push();
            matrices.translate(offsetX, offsetY, offsetZ);
            matrices.multiply(cameraRotation);

            float width = 1.35f + (baseStrength * 0.35f);
            float height = 1.85f + (baseStrength * 0.45f);
            Matrix4f matrix = matrices.peek().getPositionMatrix();

            vertex(buffer, matrix, -width, -height, 0.0f, 1.0f, r, g, b, alphaInt);
            vertex(buffer, matrix, -width, height, 0.0f, 0.0f, r, g, b, alphaInt);
            vertex(buffer, matrix, width, height, 1.0f, 0.0f, r, g, b, alphaInt);
            vertex(buffer, matrix, width, -height, 1.0f, 1.0f, r, g, b, alphaInt);

            matrices.pop();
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
