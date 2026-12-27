package com.example.aethonvisuals.render;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HudArrowRenderer {

    private static final double MAX_DISTANCE = 48.0;
    private static final double MAX_DIST_SQ = MAX_DISTANCE * MAX_DISTANCE;
    private static final float TRIANGLE_H = 10.0f;   // высота стрелки при Size 100%
    private static final float TRIANGLE_W = 8.0f;    // ширина основания при Size 100%
    private static final float EDGE_SOFTNESS = 1.4f; // мягкость края стрелки, px
    private static final float HALO_SOFTNESS = 5.0f; // мягкость свечения, px (в масштабе halo)
    private static final float HALO_ALPHA = 0.35f;   // сила свечения

    // Кэш пары текстур «стрелка + halo» по размеру в пикселях (шаг Size — 0.25, всего 11 размеров)
    private static final Map<Integer, CachedArrow> CACHE = new HashMap<>();

    private record CachedArrow(Identifier arrowId, Identifier haloId, int w, int h, int hw, int hh) {}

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

        int color = config.arrowsColor & 0xFFFFFF;
        float size = MathHelper.clamp(config.arrowsSize, 0.5f, 3.0f);
        CachedArrow textures = getTextures(size);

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

            drawArrow(context, cx, cy, radius, -angle, color, textures);
        }
    }

    // ===== Текстуры: генерируются под точный размер и рисуются 1:1 — гладко без сэмплера =====

    private static CachedArrow getTextures(float size) {
        int w = Math.max(4, Math.round(TRIANGLE_W * size));
        int h = Math.max(5, Math.round(TRIANGLE_H * size));
        int hw = w * 2 + 8;  // halo с запасом под мягкое свечение
        int hh = h * 2 + 8;
        int key = (w << 16) | h;
        CachedArrow cached = CACHE.get(key);
        if (cached != null) return cached;

        Identifier arrowId = Identifier.of("aethonvisuals", "hud/arrow_" + w + "x" + h);
        Identifier haloId = Identifier.of("aethonvisuals", "hud/arrow_halo_" + w + "x" + h);

        registerTexture(arrowId, w, h, EDGE_SOFTNESS, 1.0f);
        registerTexture(haloId, hw, hh, HALO_SOFTNESS, HALO_ALPHA);

        CachedArrow entry = new CachedArrow(arrowId, haloId, w, h, hw, hh);
        CACHE.put(key, entry);
        return entry;
    }

    // Канвас w×h; треугольник «носиком вверх» занимает его целиком: кончик вверху по центру,
    // основание внизу. Альфа = плавный переход по знаковому расстоянию до контура.
    private static void registerTexture(Identifier id, int w, int h, float softness, float alphaScale) {
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, w, h, false);
        float tipX = (w - 1) / 2.0f;
        float blX = 0.5f, brX = w - 0.5f;
        float baseY = h - 0.5f;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float px = x + 0.5f;
                float py = y + 0.5f;

                boolean inside = insideTriangle(px, py, tipX, 0.5f, blX, baseY, brX, baseY);
                float dEdge = Math.min(
                        Math.min(
                                distanceToSegment(px, py, tipX, 0.5f, blX, baseY),
                                distanceToSegment(px, py, blX, baseY, brX, baseY)),
                        distanceToSegment(px, py, brX, baseY, tipX, 0.5f));

                float sd = inside ? dEdge : -dEdge;
                float alpha = MathHelper.clamp(0.5f + sd / (2.0f * softness), 0.0f, 1.0f) * alphaScale;
                int a = Math.round(alpha * 255.0f);
                if (a > 0) {
                    image.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
                }
            }
        }

        NativeImageBackedTexture texture = new NativeImageBackedTexture(() -> "aethonvisuals", image);
        texture.upload();
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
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

    // Стрелка рисуется «носиком вверх», поворот ставит её в сторону игрока.
    // Кончик лежит ровно на радиусе, основание смотрит к прицелу. Текстуры рисуются 1:1,
    // поэтому мягкий край сохраняется при любом Size — ступенек не будет.
    private static void drawArrow(DrawContext context, float cx, float cy,
                                  float radius, float rotation, int color, CachedArrow textures) {
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(cx, cy);
        matrices.rotate(rotation); // радианы

        int w = textures.w();
        int h = textures.h();
        int hw = textures.hw();
        int hh = textures.hh();

        // Кончик стрелки (первая строка текстуры) лежит ровно на радиусе
        int x = -w / 2;
        int yTop = Math.round(-radius) - 1;

        // Мягкое свечение позади стрелки: центр halo совмещён с центром стрелки
        int haloX = x - (hw - w) / 2;
        int haloY = yTop - (hh - h) / 2;
        int haloColor = (Math.round(HALO_ALPHA * 255.0f) << 24) | color;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, textures.haloId(),
                haloX, haloY, 0.0f, 0.0f, hw, hh, hw, hh, haloColor);

        // Сама стрелка
        context.drawTexture(RenderPipelines.GUI_TEXTURED, textures.arrowId(),
                x, yTop, 0.0f, 0.0f, w, h, w, h, color);

        matrices.popMatrix();
    }
}
