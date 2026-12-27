package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class EntityBoxRenderer {
    private static final double MAX_DISTANCE = 64.0;
    private static final double MAX_DIST_SQ = MAX_DISTANCE * MAX_DISTANCE;
    private static final int R = 255;
    private static final int G = 255;
    private static final int B = 255;
    private static final int A = 170;

    public static void render(WorldRenderContext context) {
        ModConfig config = ModConfig.get();
        if (!config.entityBoxEnabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;

        Camera camera = client.gameRenderer.getCamera();
        Vec3d camPos = camera.getCameraPos();

        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        List<Entity> targets = new ArrayList<>();
        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player) continue;
            if (entity.isSpectator()) continue;
            if (!entity.isAlive()) continue;
            if (entity.squaredDistanceTo(camPos.x, camPos.y, camPos.z) > MAX_DIST_SQ) continue;
            targets.add(entity);
        }
        if (targets.isEmpty()) return;

        VertexConsumer buffer = consumers.getBuffer(RenderLayer.getLines());
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        for (Entity entity : targets) {
            Box box = entity.getBoundingBox();
            drawBox(buffer, matrix,
                    box.minX - camPos.x, box.minY - camPos.y, box.minZ - camPos.z,
                    box.maxX - camPos.x, box.maxY - camPos.y, box.maxZ - camPos.z);
        }
    }

    private static void drawBox(VertexConsumer buffer, Matrix4f matrix,
                                double x1, double y1, double z1, double x2, double y2, double z2) {
        // Нижняя грань
        edge(buffer, matrix, x1, y1, z1, x2, y1, z1);
        edge(buffer, matrix, x2, y1, z1, x2, y1, z2);
        edge(buffer, matrix, x2, y1, z2, x1, y1, z2);
        edge(buffer, matrix, x1, y1, z2, x1, y1, z1);
        // Верхняя грань
        edge(buffer, matrix, x1, y2, z1, x2, y2, z1);
        edge(buffer, matrix, x2, y2, z1, x2, y2, z2);
        edge(buffer, matrix, x2, y2, z2, x1, y2, z2);
        edge(buffer, matrix, x1, y2, z2, x1, y2, z1);
        // Вертикальные рёбра
        edge(buffer, matrix, x1, y1, z1, x1, y2, z1);
        edge(buffer, matrix, x2, y1, z1, x2, y2, z1);
        edge(buffer, matrix, x2, y1, z2, x2, y2, z2);
        edge(buffer, matrix, x1, y1, z2, x1, y2, z2);
    }

    private static void edge(VertexConsumer buffer, Matrix4f matrix,
                             double x1, double y1, double z1, double x2, double y2, double z2) {
        float dx = (float) (x2 - x1);
        float dy = (float) (y2 - y1);
        float dz = (float) (z2 - z1);
        float len = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-5f) return;
        float nx = dx / len;
        float ny = dy / len;
        float nz = dz / len;

        buffer.vertex(matrix, (float) x1, (float) y1, (float) z1)
                .color(R, G, B, A)
                .normal(nx, ny, nz);
        buffer.vertex(matrix, (float) x2, (float) y2, (float) z2)
                .color(R, G, B, A)
                .normal(nx, ny, nz);
    }
}
