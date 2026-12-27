package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HudArrowRenderer {

    private static final double MAX_DISTANCE = 48.0;
    private static final double MAX_DIST_SQ = MAX_DISTANCE * MAX_DISTANCE;
    private static final int TRIANGLE_ROWS = 6;      // «ступеньки» треугольника
    private static final float TRIANGLE_H = 10.0f;   // длина стрелки при Size 100%
    private static final float TRIANGLE_W = 8.0f;    // ширина основания при Size 100%

    public static void render(DrawContext context) {
        ModConfig config = ModConfig.get();
        if (!config.arrowsEnabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (client.world == null || player == null) return;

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

        int color = config.arrowsColor;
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

    // Стрелка рисуется «носиком вверх» в локальных координатах, поворот ставит её в нужную сторону.
    // Кончик (вершина треугольника) — на радиусе, в направлении цели.
    private static void drawArrow(DrawContext context, float cx, float cy,
                                  float radius, float rotation, int color, float size) {
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(cx, cy);
        matrices.rotate(rotation); // радианы

        float triH = TRIANGLE_H * size;
        float triW = TRIANGLE_W * size;
        float rowH = triH / TRIANGLE_ROWS;

        // Ступенчатый треугольник: от узкого кончика (на радиусе) к широкому основанию
        for (int i = 0; i < TRIANGLE_ROWS; i++) {
            float halfW = (triW * (i + 1) / TRIANGLE_ROWS) / 2.0f;
            int y0 = Math.round(-radius + i * rowH);
            int y1 = Math.round(-radius + (i + 1) * rowH) + 1;
            context.fill(Math.round(-halfW), y0, Math.round(halfW), y1, color);
        }

        matrices.popMatrix();
    }
}
