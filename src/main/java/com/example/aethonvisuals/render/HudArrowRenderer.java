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
    private static final float TRIANGLE_W = 9.0f;    // ширина стрелки при Size 100% (GUI-пиксели)
    private static final float TRIANGLE_H = 12.0f;   // высота стрелки при Size 100%
    private static final float EDGE_SOFTNESS = 1.0f; // мягкость края стрелки

    private static final Map<Integer, CachedArrows> CACHE = new HashMap<>();

    private record CachedArrows(Identifier arrowId, Identifier outlineId, Identifier haloId,
                                int w, int h, int ow, int oh, int hw, int hh) {}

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

        float maxR = Math.min(cx, cy) - 8.0f;
        float radius = MathHelper.clamp(maxR * MathHelper.clamp(config.arrowsRadius, 0.4f, 1.5f), 16.0f, maxR);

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

        float yawRad = (float) Math.toRadians(player.getYaw());
        float viewX = -MathHelper.sin(yawRad);
        float viewZ = MathHelper.cos(yawRad);

        int rgb = config.arrowsColor & 0xFFFFFF;
        int arrowColor = 0xFF000000 | rgb;      // альфа - старшие 8 бит, стрелка непрозрачная
        int haloColor = (0x4C << 24) | rgb;     // свечение ~30%

        // Текстуры считаем в РЕАЛЬНЫХ пикселях экрана: умножаем на GUI-масштаб,
        // чтобы стрелка рисовалась пиксель-в-пиксель без блочности.
        float guiScale = client.getWindow().getScaleFactor();
        float size = MathHelper.clamp(config.arrowsSize, 0.5f, 3.0f);
        CachedArrows textures = getTextures(size, guiScale);

        for (AbstractClientPlayerEntity target : targets) {
            double dx = target.getX() - player.getX();
            double dz = target.getZ() - player.getZ();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (horizontal < 0.5) continue;

            double toX = dx / horizontal;
            double toZ = dz / horizontal;

            double dot = viewX * toX + viewZ * toZ;
            double cross = viewX * toZ - viewZ * toX;
            float angle = (float) Math.atan2(cross, dot);

            // Без минуса: положительный угол = цель справа, и носик должен смотреть вправо
            drawArrow(context, cx, cy, radius, angle, arrowColor, haloColor, textures);
        }
    }

    // ===== Текстуры в разрешении экрана =====

    private static CachedArrows getTextures(float size, float guiScale) {
        int w = Math.max(8, Math.round(TRIANGLE_W * size * guiScale));
        int h = Math.max(10, Math.round(TRIANGLE_H * size * guiScale));
        int pad = Math.max(2, Math.round(2.0f * guiScale));
        int ow = w + pad * 2;
        int oh = h + pad * 2;
        int hw = w * 2;
        int hh = h * 2;
        int key = (w << 16) | h;
        CachedArrows cached = CACHE.get(key);
        if (cached != null) return cached;

        Identifier arrowId = Identifier.of("aethonvisuals", "hud/arrow_" + w + "x" + h);
        Identifier outlineId = Identifier.of("aethonvisuals", "hud/arrow_outline_" + w + "x" + h);
        Identifier haloId = Identifier.of("aethonvisuals", "hud/arrow_halo_" + w + "x" + h);

        // Стрелка: чёткий треугольник "носиком вверх" с мягким краем
        registerTriangle(arrowId, w, h,
                (w - 1) / 2.0f, 0.5f, 0.5f, h - 0.5f, w - 0.5f, h - 0.5f,
                EDGE_SOFTNESS, 1.0f);

        // Обводка: тот же треугольник, расширенный на pad по всему периметру
        registerTriangle(outlineId, ow, oh,
                (ow - 1) / 2.0f, 0.5f, 0.5f, oh - 0.5f, ow - 0.5f, oh - 0.5f,
                1.0f, 1.0f);

        // Мягкое свечение: радиальный градиент позади стрелки
        registerHalo(haloId, hw, hh);

        CachedArrows entry = new CachedArrows(arrowId, outlineId, haloId, w, h, ow, oh, hw, hh);
        CACHE.put(key, entry);
        return entry;
    }

    private static void registerTriangle(Identifier id, int canvasW, int canvasH,
                                         float ax, float ay, float bx, float by, float cx, float cy,
                                         float softness, float alphaScale) {
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, canvasW, canvasH, false);

        for (int y = 0; y < canvasH; y++) {
            for (int x = 0; x < canvasW; x++) {
                float px = x + 0.5f;
                float py = y + 0.5f;

                boolean inside = insideTriangle(px, py, ax, ay, bx, by, cx, cy);
                float dEdge = Math.min(
                        Math.min(
                                distanceToSegment(px, py, ax, ay, bx, by),
                                distanceToSegment(px, py, bx, by, cx, cy)),
                        distanceToSegment(px, py, cx, cy, ax, ay));

                float sd = inside ? dEdge : -dEdge;
                float alpha = MathHelper.clamp(0.5f + sd / (2.0f * softness), 0.0f, 1.0f) * alphaScale;
                int a = Math.round(alpha * 255.0f);
                if (a > 0) {
                    image.setColorArgb(x, y, (a << 24) | 0x00FFFFFF);
                }
            }
        }

        registerImage(id, image);
    }

    private static void registerHalo(Identifier id, int w, int h) {
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, w, h, false);
        float cx = (w - 1) / 2.0f;
        float cy = (h - 1) / 2.0f;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float dx = (x - cx) / cx;
                float dy = (y - cy) / cy;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                float a = d >= 1.0f ? 0.0f : (float) Math.pow(1.0f - d, 2.2f) * 0.9f;
                int ai = Math.round(a * 255.0f);
                if (ai > 0) {
                    image.setColorArgb(x, y, (ai << 24) | 0x00FFFFFF);
                }
            }
        }

        registerImage(id, image);
    }

    private static void registerImage(Identifier id, NativeImage image) {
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

    private static void drawArrow(DrawContext context, float cx, float cy,
                                  float radius, float rotation,
                                  int arrowColor, int haloColor, CachedArrows t) {
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(cx, cy);
        matrices.rotate(rotation);

        int w = t.w();
        int h = t.h();
        int ow = t.ow();
        int oh = t.oh();
        int hw = t.hw();
        int hh = t.hh();

        // Позиция в GUI-пикселях: кончик лежит ровно на радиусе
        int x = -w / 2;
        int yTop = -Math.round(radius);

        int outlineX = x - (ow - w) / 2;
        int outlineY = yTop - (oh - h) / 2;

        int haloX = -hw / 2;
        int haloY = yTop + h / 2 - hh / 2;

        // Порядок: свечение -> тёмная обводка -> яркая стрелка
        context.drawTexture(RenderPipelines.GUI_TEXTURED, t.haloId(),
                haloX, haloY, 0.0f, 0.0f, hw, hh, hw, hh, haloColor);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, t.outlineId(),
                outlineX, outlineY, 0.0f, 0.0f, ow, oh, ow, oh, 0xD9000000);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, t.arrowId(),
                x, yTop, 0.0f, 0.0f, w, h, w, h, arrowColor);

        matrices.popMatrix();
    }
}
