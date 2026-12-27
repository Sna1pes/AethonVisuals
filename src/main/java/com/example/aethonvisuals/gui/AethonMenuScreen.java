package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.function.BooleanSupplier;

public class AethonMenuScreen extends Screen {

    // ===== Макет =====
    private static final int GAP = 6;
    private static final int HEADER_H = 16;
    private static final int ROW_H = 15;
    private static final int PAD = 4;

    // высота блока настроек внутри панели
    private static final int EXPANDED_AURA_H = 134;
    private static final int EXPANDED_ARROWS_H = 42;

    // смещения внутри настроек Aura (от начала блока настроек)
    private static final int S_GLOW_LBL = 2;
    private static final int S_GLOW_TRK = 12;
    private static final int S_COLOR_LBL = 24;
    private static final int S_SV = 34;
    private static final int S_SV_H = 28;
    private static final int S_HUE = 66;
    private static final int S_HUE_H = 6;
    private static final int S_LOWHP = 78;
    private static final int S_BLINK_LBL = 92;
    private static final int S_BLINK_TRK = 102;
    private static final int S_THR_LBL = 114;
    private static final int S_THR_TRK = 124;

    // смещения внутри настроек Player Arrows
    private static final int S_SIZE_LBL = 2;
    private static final int S_SIZE_TRK = 12;
    private static final int S_RAD_LBL = 24;
    private static final int S_RAD_TRK = 34;

    private static final int DRAG_NONE = 0;
    private static final int DRAG_GLOW = 1;
    private static final int DRAG_BLINK = 2;
    private static final int DRAG_THRESHOLD = 3;
    private static final int DRAG_SIZE = 4;
    private static final int DRAG_RADIUS = 5;
    private static final int DRAG_SV = 6;
    private static final int DRAG_HUE = 7;

    private static final String[] CATEGORIES = {"Visuals", "Combat", "Movement", "HUD", "Misc"};

    private static final int ACCENT = 0x00E5FF;
    private static final int ACCENT_SOLID = 0xFF000000 | ACCENT;
    private static final int RED_ACCENT = 0xFFFF4D5E;
    private static final int HP_VAL_COLOR = 0xFFFF8F98;
    private static final int COL_PANEL = 0xF20C0C12;
    private static final int COL_BORDER = 0xFF2A2A34;
    private static final int COL_SETTINGS_BG = 0xFF101016;
    private static final int COL_WHITE = 0xFFFFFFFF;
    private static final int COL_GRAY = 0xFFA8B0B8;
    private static final int COL_TRACK = 0xFF1C1C24;
    private static final int COL_KNOB_OFF = 0xFF7A828B;
    private static final int COL_ROW_HOVER = 0x16FFFFFF;

    private interface BooleanSetter {
        void set(boolean value);
    }

    private record Feature(String label, BooleanSupplier getter, BooleanSetter setter, boolean hasSettings) {}

    private int panelW;
    private int startX;
    private int panelY;
    private int expandedCategory = -1;
    private int dragMode = DRAG_NONE;

    // HSV-состояние палитры, синхронизируется с config.color
    private float hue;
    private float sat;
    private float val = 1.0f;

    public AethonMenuScreen(Screen parent) {
        super(Text.literal("AethonVisuals"));
    }

    @Override
    protected void init() {
        panelW = MathHelper.clamp((this.width - 16 - 4 * GAP) / 5, 84, 118);
        startX = (this.width - (5 * panelW + 4 * GAP)) / 2;
        panelY = Math.max(8, (this.height - 130) / 2);
    }

    // ===== Геометрия =====

    private Feature[] featuresOf(int category) {
        ModConfig config = ModConfig.get();
        return switch (category) {
            case 0 -> new Feature[]{new Feature("Aura", () -> config.enabled, v -> config.enabled = v, true)};
            case 3 -> new Feature[]{new Feature("Player Arrows", () -> config.arrowsEnabled, v -> config.arrowsEnabled = v, true)};
            default -> new Feature[0];
        };
    }

    private int panelX(int i) {
        return startX + i * (panelW + GAP);
    }

    private int panelH(int i) {
        int rows = featuresOf(i).length;
        int h = HEADER_H + rows * ROW_H + PAD;
        if (expandedCategory == i) {
            h += "Aura".equals(featuresOf(i)[0].label()) ? EXPANDED_AURA_H : EXPANDED_ARROWS_H;
        }
        return h;
    }

    private int innerX(int i) {
        return panelX(i) + 8;
    }

    private int innerW() {
        return panelW - 16;
    }

    private int settingsTop(int i) {
        return panelY + HEADER_H + featuresOf(i).length * ROW_H + 2;
    }

    private static boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ===== Отрисовка =====

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        var tr = getTextRenderer();

        for (int i = 0; i < CATEGORIES.length; i++) {
            int x = panelX(i);
            int y = panelY;
            int h = panelH(i);
            Feature[] feats = featuresOf(i);

            // Панель: тёмный фон с округлыми углами и тонкой рамкой
            drawRounded(context, x, y, panelW, h, COL_BORDER);
            drawRounded(context, x + 1, y + 1, panelW - 2, h - 2, COL_PANEL);

            // Шапка категории
            context.fill(x + 1, y + 1, x + panelW - 1, y + HEADER_H, COL_SETTINGS_BG);
            context.drawText(tr, CATEGORIES[i], x + 8, y + 4, COL_WHITE, true);
            context.fill(x + 4, y + HEADER_H, x + panelW - 4, y + HEADER_H + 1, COL_BORDER);

            // Строки функций
            for (int j = 0; j < feats.length; j++) {
                Feature f = feats[j];
                int rowY = y + HEADER_H + j * ROW_H;
                boolean hovered = inRect(mouseX, mouseY, x + 4, rowY, panelW - 8, ROW_H);
                if (hovered) {
                    context.fill(x + 4, rowY, x + panelW - 4, rowY + ROW_H, COL_ROW_HOVER);
                }
                boolean on = f.getter().getAsBoolean();
                context.drawText(tr, f.label(), x + 8, rowY + 4, on ? COL_WHITE : COL_GRAY, true);
                drawToggle(context, on, x + panelW - 8 - 16, rowY + (ROW_H - 8) / 2, ACCENT);
            }

            // Раскрытые настройки — под строками внутри той же панели
            if (expandedCategory == i && feats.length > 0) {
                Feature f = feats[0];
                int sx = innerX(i);
                int w = innerW();
                int top = settingsTop(i);

                context.fill(x + 2, top, x + panelW - 2, y + h - 2, COL_SETTINGS_BG);
                context.fill(x + 2, top, x + 4, y + h - 2, 0xA0000000 | ACCENT);

                if ("Aura".equals(f.label())) {
                    drawSlider(context, "Glow Strength", pct(ModConfig.get().glowStrength),
                            sx, y + top + S_GLOW_LBL, w,
                            sliderT(ModConfig.get().glowStrength, 0.1f, 1.0f), dragMode == DRAG_GLOW);

                    context.drawText(tr, "Color", sx, y + top + S_COLOR_LBL, COL_GRAY, true);
                    String hex = String.format("#%06X", ModConfig.get().color & 0xFFFFFF);
                    int swX = x + panelW - 8 - 8;
                    context.drawText(tr, hex, swX - 4 - tr.getWidth(hex), y + top + S_COLOR_LBL, COL_WHITE, true);
                    context.fill(swX, y + top + S_COLOR_LBL, swX + 8, y + top + S_COLOR_LBL + 8, ModConfig.get().color);
                    context.fill(swX, y + top + S_COLOR_LBL, swX + 8, y + top + S_COLOR_LBL + 1, COL_BORDER);
                    context.fill(swX, y + top + S_COLOR_LBL + 7, swX + 8, y + top + S_COLOR_LBL + 8, COL_BORDER);
                    context.fill(swX, y + top + S_COLOR_LBL, swX + 1, y + top + S_COLOR_LBL + 8, COL_BORDER);
                    context.fill(swX + 7, y + top + S_COLOR_LBL, swX + 8, y + top + S_COLOR_LBL + 8, COL_BORDER);

                    drawColorPicker(context, sx, y + top + S_SV, w, S_SV_H);
                    drawHueBar(context, sx, y + top + S_HUE, w);

                    context.drawText(tr, "Low HP Red Blink", sx, y + top + S_LOWHP + 1, COL_GRAY, true);
                    drawToggle(context, ModConfig.get().lowHpBlinkEnabled,
                            x + panelW - 8 - 16, y + top + S_LOWHP, RED_ACCENT);

                    drawSlider(context, "Blink Speed", String.format("%.1f", ModConfig.get().blinkSpeed),
                            sx, y + top + S_BLINK_LBL, w,
                            sliderT(ModConfig.get().blinkSpeed, 0.5f, 10.0f), dragMode == DRAG_BLINK);
                    drawSlider(context, "Threshold", Math.round(ModConfig.get().lowHealthThreshold * 20.0f) + " HP",
                            sx, y + top + S_THR_LBL, w,
                            sliderT(ModConfig.get().lowHealthThreshold, 0.05f, 1.0f), dragMode == DRAG_THRESHOLD);
                } else if ("Player Arrows".equals(f.label())) {
                    drawSlider(context, "Size", pct(ModConfig.get().arrowsSize),
                            sx, y + top + S_SIZE_LBL, w,
                            sliderT(ModConfig.get().arrowsSize, 0.5f, 3.0f), dragMode == DRAG_SIZE);
                    drawSlider(context, "Radius", pct(ModConfig.get().arrowsRadius),
                            sx, y + top + S_RAD_LBL, w,
                            sliderT(ModConfig.get().arrowsRadius, 0.4f, 1.5f), dragMode == DRAG_RADIUS);
                }
            }
        }
    }

    private void drawSlider(DrawContext context, String label, String value, int x, int y, int w, float t, boolean active) {
        var tr = getTextRenderer();
        context.drawText(tr, label, x, y, COL_GRAY, true);
        int vw = tr.getWidth(value);
        context.drawText(tr, value, x + w - vw, y, active ? ACCENT_SOLID : COL_WHITE, true);

        int ty = y + 10;
        int kx = x + (int) (t * (w - 4));
        context.fill(x, ty, x + w, ty + 3, COL_TRACK);
        int fillPart = active ? ACCENT_SOLID : 0xC0000000 | ACCENT;
        context.fill(x, ty, kx + 2, ty + 3, fillPart);
        context.fill(kx, ty - 2, kx + 4, ty + 5, ACCENT_SOLID);
    }

    private void drawToggle(DrawContext context, boolean on, int x, int y, int accent) {
        int trackColor = on ? 0xC0000000 | accent : COL_TRACK;
        int knobColor = on ? COL_WHITE : COL_KNOB_OFF;
        int w = 16;
        int h = 8;
        context.fill(x + 3, y, x + w - 3, y + h, trackColor);
        context.fill(x + 1, y + 2, x + w - 1, y + h - 2, trackColor);
        context.fill(x + 2, y + 1, x + w - 2, y + h - 1, trackColor);
        int kx = on ? x + w - 7 : x + 1;
        drawRounded(context, kx, y + 1, 6, 6, knobColor);
    }

    private void drawColorPicker(DrawContext context, int x, int y, int w, int h) {
        int cols = 16;
        int rows = 10;
        for (int i = 0; i < cols; i++) {
            float s = i / (float) (cols - 1);
            int base = hsvToRgb(hue, s, 1.0f);
            int sx = x + i * w / cols;
            int ex = x + (i + 1) * w / cols;
            context.fill(sx, y, ex, y + h, 0xFF000000 | base);
            int whiteAlpha = Math.round(255.0f * (1.0f - s));
            if (whiteAlpha > 0) {
                context.fill(sx, y, ex, y + h, (whiteAlpha << 24) | 0x00FFFFFF);
            }
        }
        for (int j = 0; j < rows; j++) {
            float v = 1.0f - j / (float) (rows - 1);
            int blackAlpha = Math.round(255.0f * (1.0f - v));
            if (blackAlpha > 0) {
                int sy = y + j * h / rows;
                int ey = y + (j + 1) * h / rows;
                context.fill(x, sy, x + w, ey, blackAlpha << 24);
            }
        }
        drawFrame(context, x, y, w, h);

        int cx = x + (int) (sat * (w - 1));
        int cy = y + (int) ((1.0f - val) * (h - 1));
        context.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFF000000);
        context.fill(cx - 1, cy - 1, cx + 2, cy + 2, COL_WHITE);
    }

    private void drawHueBar(DrawContext context, int x, int y, int w) {
        int segs = 12;
        for (int i = 0; i < segs; i++) {
            float hh = i / (float) segs;
            int c = hsvToRgb(hh, 1.0f, 1.0f);
            context.fill(x + i * w / segs, y, x + (i + 1) * w / segs, y + S_HUE_H, 0xFF000000 | c);
        }
        drawFrame(context, x, y, w, S_HUE_H);
        int hx = x + (int) (hue * (w - 1));
        context.fill(hx - 1, y - 1, hx + 2, y + S_HUE_H + 1, COL_WHITE);
    }

    private void drawFrame(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + 1, COL_BORDER);
        context.fill(x, y + h - 1, x + w, y + h, COL_BORDER);
        context.fill(x, y, x + 1, y + h, COL_BORDER);
        context.fill(x + w - 1, y, x + w, y + h, COL_BORDER);
    }

    // Округлённые углы 2px — только на fill, без новых API
    private void drawRounded(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x + 2, y, x + w - 2, y + h, color);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        context.fill(x, y + 2, x + w, y + h - 2, color);
    }

    private static String pct(float v) {
        return Math.round(v * 100.0f) + "%";
    }

    private static float sliderT(float v, float min, float max) {
        return MathHelper.clamp((v - min) / (max - min), 0.0f, 1.0f);
    }

    private static float snap(float min, float max, float step, float t) {
        float v = min + t * (max - min);
        v = Math.round(v / step) * step;
        return MathHelper.clamp(v, min, max);
    }

    // ===== HSV =====

    private static int hsvToRgb(float h, float s, float v) {
        int r;
        int g;
        int b;
        if (s <= 0.0f) {
            int c = Math.round(v * 255.0f);
            r = c;
            g = c;
            b = c;
        } else {
            float hf = (h - (float) Math.floor(h)) * 6.0f;
            int i = (int) hf;
            float f = hf - i;
            float p = v * (1.0f - s);
            float q = v * (1.0f - s * f);
            float t = v * (1.0f - s * (1.0f - f));
            float fr;
            float fg;
            float fb;
            switch (i) {
                case 1 -> { fr = q; fg = v; fb = p; }
                case 2 -> { fr = p; fg = v; fb = t; }
                case 3 -> { fr = p; fg = q; fb = v; }
                case 4 -> { fr = t; fg = p; fb = v; }
                case 5 -> { fr = v; fg = p; fb = q; }
                default -> { fr = v; fg = t; fb = p; }
            }
            r = Math.round(fr * 255.0f);
            g = Math.round(fg * 255.0f);
            b = Math.round(fb * 255.0f);
        }
        return (r << 16) | (g << 8) | b;
    }

    private static float[] rgbToHsv(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        float max = Math.max(r, Math.max(g, b)) / 255.0f;
        float min = Math.min(r, Math.min(g, b)) / 255.0f;
        float d = max - min;
        float h;
        float s = max <= 0.0f ? 0.0f : d / max;
        if (d <= 0.0f) {
            h = 0.0f;
        } else {
            if (max == r / 255.0f) {
                h = ((g - b) / 255.0f) / d;
            } else if (max == g / 255.0f) {
                h = 2.0f + ((b - r) / 255.0f) / d;
            } else {
                h = 4.0f + ((r - g) / 255.0f) / d;
            }
            h /= 6.0f;
            if (h < 0.0f) h += 1.0f;
        }
        return new float[]{h, s, max};
    }

    // ===== Ввод =====

    private void applySlider(int mode, int mx) {
        ModConfig config = ModConfig.get();
        int x = innerX(expandedCategory);
        int w = innerW();
        float t = MathHelper.clamp((mx - x) / (float) w, 0.0f, 1.0f);
        switch (mode) {
            case DRAG_GLOW -> config.glowStrength = snap(0.1f, 1.0f, 0.05f, t);
            case DRAG_BLINK -> config.blinkSpeed = snap(0.5f, 10.0f, 0.5f, t);
            case DRAG_THRESHOLD -> config.lowHealthThreshold = snap(0.05f, 1.0f, 0.05f, t);
            case DRAG_SIZE -> config.arrowsSize = snap(0.5f, 3.0f, 0.25f, t);
            case DRAG_RADIUS -> config.arrowsRadius = snap(0.4f, 1.5f, 0.1f, t);
            default -> { }
        }
    }

    private void applyPicker(int mx, int my) {
        ModConfig config = ModConfig.get();
        int x = innerX(expandedCategory);
        int y = panelY + settingsTop(expandedCategory) + S_SV;
        sat = MathHelper.clamp((mx - x) / (float) innerW(), 0.0f, 1.0f);
        val = MathHelper.clamp(1.0f - (my - y) / (float) S_SV_H, 0.0f, 1.0f);
        config.color = 0xFF000000 | hsvToRgb(hue, sat, val);
    }

    private void applyHue(int mx) {
        ModConfig config = ModConfig.get();
        int x = innerX(expandedCategory);
        hue = MathHelper.clamp((mx - x) / (float) innerW(), 0.0f, 1.0f);
        config.color = 0xFF000000 | hsvToRgb(hue, sat, val);
    }

    private void syncPickerFromConfig() {
        float[] hsv = rgbToHsv(ModConfig.get().color & 0xFFFFFF);
        hue = hsv[0];
        sat = hsv[1];
        val = Math.max(hsv[2], 0.05f);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();
        int button = click.button();

        boolean overAnyPanel = false;
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (inRect(mx, my, panelX(i), panelY, panelW, panelH(i))) {
                overAnyPanel = true;
            }
        }
        if (!overAnyPanel) {
            close();
            return true;
        }

        ModConfig config = ModConfig.get();

        // Панели: строки и настройки
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (!inRect(mx, my, panelX(i), panelY, panelW, panelH(i))) continue;
            int x = panelX(i);
            Feature[] feats = featuresOf(i);
            if (button == 0 || button == 1) {
                for (int j = 0; j < feats.length; j++) {
                    Feature f = feats[j];
                    int rowY = panelY + HEADER_H + j * ROW_H;
                    if (inRect(mx, my, x + 4, rowY, panelW - 8, ROW_H)) {
                        if (button == 0) {
                            f.setter().set(!f.getter().getAsBoolean());
                            ModConfig.save();
                            return true;
                        }
                        if (button == 1 && f.hasSettings) {
                            expandedCategory = (expandedCategory == i) ? -1 : i;
                            if (expandedCategory == i) {
                                syncPickerFromConfig();
                            }
                            return true;
                        }
                    }
                }
            }

            // Настройки внутри раскрытой панели
            if (expandedCategory == i && feats.length > 0 && button == 0) {
                String label = feats[0].label();
                int sx = innerX(i);
                int w = innerW();
                int top = settingsTop(i);
                int py = panelY + top;

                if ("Aura".equals(label)) {
                    if (inRect(mx, my, sx, py + S_GLOW_TRK - 2, w, 10)) {
                        dragMode = DRAG_GLOW;
                        applySlider(DRAG_GLOW, mx);
                        return true;
                    }
                    if (inRect(mx, my, sx, py + S_SV, w, S_SV_H)) {
                        dragMode = DRAG_SV;
                        applyPicker(mx, my);
                        return true;
                    }
                    if (inRect(mx, my, sx, py + S_HUE - 2, w, S_HUE_H + 4)) {
                        dragMode = DRAG_HUE;
                        applyHue(mx);
                        return true;
                    }
                    if (inRect(mx, my, sx, py + S_LOWHP - 2, w, 14)) {
                        config.lowHpBlinkEnabled = !config.lowHpBlinkEnabled;
                        ModConfig.save();
                        return true;
                    }
                    if (inRect(mx, my, sx, py + S_BLINK_TRK - 2, w, 10)) {
                        dragMode = DRAG_BLINK;
                        applySlider(DRAG_BLINK, mx);
                        return true;
                    }
                    if (inRect(mx, my, sx, py + S_THR_TRK - 2, w, 10)) {
                        dragMode = DRAG_THRESHOLD;
                        applySlider(DRAG_THRESHOLD, mx);
                        return true;
                    }
                } else if ("Player Arrows".equals(label)) {
                    if (inRect(mx, my, sx, py + S_SIZE_TRK - 2, w, 10)) {
                        dragMode = DRAG_SIZE;
                        applySlider(DRAG_SIZE, mx);
                        return true;
                    }
                    if (inRect(mx, my, sx, py + S_RAD_TRK - 2, w, 10)) {
                        dragMode = DRAG_RADIUS;
                        applySlider(DRAG_RADIUS, mx);
                        return true;
                    }
                }
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragMode != DRAG_NONE) {
            int mx = (int) click.x();
            int my = (int) click.y();
            if (dragMode == DRAG_SV) {
                applyPicker(mx, my);
            } else if (dragMode == DRAG_HUE) {
                applyHue(mx);
            } else {
                applySlider(dragMode, mx);
            }
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragMode != DRAG_NONE) {
            dragMode = DRAG_NONE;
            ModConfig.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
