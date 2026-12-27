package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import com.mojang.blaze3d.pipeline.RenderPipelines;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HudArrowRenderer {

    private static final double MAX_DISTANCE = 48.0;
    private static final double MAX_DIST_SQ = MAX_DISTANCE * MAX_DISTANCE;
    private static final float TRIANGLE_H = 10.0f;   // высота стрелки при Size 100%
    private static final float TRIANGLE_W = 8.0f;    // ширина основания при Size 100%
    private static final int TEX_SIZE = 32;          // размер текстуры стрелки
    private static final float EDGE_SOFTNESS = 1.6f; // мягкость края (в текселях) — антиалиасинг

    private static final Identifier ARROW_TEXTURE_ID = Identifier.of("aethonvisuals", "hud/arrow");
    private static boolean textureRegistered = false;

    public static void render(DrawContext context) {
        ModConfig config = ModConfig.get();
        if (!config.arrowsEnabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (client.world == null || player == null) return;

        registerTexture();

        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        float cx = w / 2.0f;
        float cy = h / 2.0f;

        // Один радиус для всех стрелок: доля от половины меньшей стороны экрана
        float maxR = Math.min(cx, cy) - 8.0f;
        float radius = MathHelper.clamp(maxR * MathHelper.clamp(config.arrowsRadius, 0.4f, 1.5f), 16.0f, maxR);

        // Те же игроки, что и для ореола. canSee НЕ проверяем — стрелки и нужны для игроков за стеной.
        List<AbstractClientPlayerEntity> targets = new ArrayList<>();
        for (AbstractClientPlayerEntity target : client.world.getPlayers()) {
            if (target == player) continue;
            if (target.isSpectator() || target.isInvisible()) continue;
            if (target.squaredDistanceTo(player) > MAX_DIST_SQ) continue;
            targets.add(target);
        }
        if (targets.isEmpty()) return;

        targets.sort(Comparator.comparingDouble(p -> p.squaredDistanceTo(player)));
        int limit = Math.max(0, config.maxVisiblePlayers);
        if (limit > 0 && targets.size() > limit) {
            targets = targets.subList(0, limit);
        }

        // Направление взгляда игрока по горизонтали
        float yawRad = (float) Math.toRadians(player.getYaw());
        float viewX = -MathHelper.sin(yawRad);
        float viewZ = MathHelper.cos(yawRad);

        int color = config.arrowsColor & 0xFFFFFF;
        float size = MathHelper.clamp(config.arrowsSize, 0.5f, 3.0f);

        for (AbstractClientPlayerEntity target : targets) {
            double dx = target.getX() - player.getX();
            double dz = target.getZ() - player.getZ();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (horizontal < 0.5) continue; // цель под ногами — стрелка неинформативна

            double toX = dx / horizontal;
            double toZ = dz / horizontal;

            // Знаковый угол между взглядом и целью: 0 — впереди, +90° — слева, −90° — справа
            double dot = viewX * toX + viewZ * toZ;
            double cross = viewX * toZ - viewZ * toX;
            float angle = (float) Math.atan2(cross, dot);

            drawArrow(context, cx, cy, radius, -angle, color, size);
        }
    }

    // ===== Гладкая стрелка: процедурная текстура с мягкими краями =====

    // Текстура генерируется один раз: белый треугольник с плавным затуханием альфы по контуру.
    // Цвет задаётся при отрисовке через tint drawTexture, поэтому внутри текстуры — чистый белый.
    private static void registerTexture() {
        if (textureRegistered) return;
        textureRegistered = true;

        NativeImage image = new NativeImage(NativeImage.Format.RGBA, TEX_SIZE, TEX_SIZE, false);

        // Треугольник «носиком вверх»: кончик вверху по центру, основание внизу
        float tipX = 16.0f, tipY = 3.0f;
        float blX = 7.0f, blY = 28.0f;   // левый нижний угол
        float brX = 25.0f, brY = 28.0f;  // правый нижний угол

        for (int y = 0; y < TEX_SIZE; y++) {
            for (int x = 0; x < TEX_SIZE; x++) {
                float px = x + 0.5f;
                float py = y + 0.5f;

                boolean inside = insideTriangle(px, py, tipX, tipY, blX, blY, brX, brY);
                float dEdge = Math.min(
                        Math.min(
                                distanceToSegment(px, py, tipX, tipY, blX, blY),
                                distanceToSegment(px, py, blX, blY, brX, brY)),
                        distanceToSegment(px, py, brX, brY, tipX, tipY));

                // Знаковое расстояние до контура: внутри — плюс, снаружи — минус.
                // Мягкая полоса по краю EDGE_SOFTNESS текселей даёт плавный край.
                float sd = inside ? dEdge : -dEdge;
                float alpha = MathHelper.clamp(0.5f + sd / (2.0f * EDGE_SOFTNESS), 0.0f, 1.0f);
                int a = Math.round(alpha * 255.0f);

                // Белый с вычисленной альфой: (alpha << 24) | 0xFFFFFF
                image.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
            }
        }

        NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
        texture.setFilter(true, true);
        texture.upload();
        MinecraftClient.getInstance().getTextureManager().registerTexture(ARROW_TEXTURE_ID, texture);
    }

    private static boolean insideTriangle(float px, float py,
                                          float ax, float ay, float bx, float by, float cx, float cy) {
        float d1 = cross(px, py, ax, ay, bx, by);
        float d2 = cross(px, py, bx, by, cx, cy);
        float d3 = cross(px, py, cx, cy, ax, ay);
        boolean hasNegative = (d1 < 0) || (d2 < 0) || (d3 < 0);
        boolean hasPositive = (d1 > 0) || (d2 > 0) || (d3 > 0);
        return !(hasNegative && hasPositive);
    }

    private static float cross(float px, float py, float ax, float ay, float bx, float by) {
        return (bx - ax) * (py - ay) - (by - ay) * (px - ax);
    }

    private static float distanceToSegment(float px, float py, float ax, float ay, float bx, float by) {
        float abx = bx - ax;
        float aby = by - ay;
        float apx = px - ax;
        float apy = py - ay;
        float denom = abx * abx + aby * aby;
        float t = denom > 0.0f ? (apx * abx + apy * aby) / denom : 0.0f;
        t = MathHelper.clamp(t, 0.0f, 1.0f);
        float dx = apx - abx * t;
        float dy = apy - aby * t;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    // ===== Отрисовка =====

    // Стрелка смотрит «носиком вверх», поворот ставит её в сторону игрока.
    // Кончик лежит ровно на радиусе, основание смотрит к прицелу. Вокруг — мягкое свечение.
    private static void drawArrow(DrawContext context, float cx, float cy,
                                  float radius, float rotation, int color, float size) {
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(cx, cy);
        matrices.rotate(rotation); // радианы

        float triH = TRIANGLE_H * size;
        float triW = TRIANGLE_W * size;
        int w = Math.max(2, Math.round(triW));
        int h = Math.max(2, Math.round(triH));

        // Подгоняем квад так, чтобы кончик текстуры (3/32 высоты) лёг ровно на радиус
        int yTop = Math.round(-radius - (3.0f / TEX_SIZE) * h);
        int x = -w / 2;

        // Мягкое свечение: та же текстура, крупнее и полупрозрачная
        float haloScale = 2.0f;
        int hw = Math.max(2, Math.round(w * haloScale));
        int hh = Math.max(2, Math.round(h * haloScale));
        int haloX = x - (hw - w) / 2;
        int haloY = yTop - (hh - h) / 2;
        int haloColor = (0x40 << 24) | color;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, ARROW_TEXTURE_ID,
                haloX, haloY, 0.0f, 0.0f, hw, hh, TEX_SIZE, TEX_SIZE, haloColor);

        // Сама стрелка
        context.drawTexture(RenderPipelines.GUI_TEXTURED, ARROW_TEXTURE_ID,
                x, yTop, 0.0f, 0.0f, w, h, TEX_SIZE, TEX_SIZE, color);

        matrices.popMatrix();
    }
}
