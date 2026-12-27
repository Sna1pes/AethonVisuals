package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class AethonMenuScreen extends Screen {

    // ===== Константы макета =====
    private static final int LEFT_W = 96;
    private static final int TITLE_H = 24;
    private static final int ROW_H = 20;
    private static final int SV_W = 118;   // ширина квадрата и полосы оттенков
    private static final int SV_H = 44;    // высота квадрата насыщенность/яркость

    private static final int ACCENT = 0x00E5FF;
    private static final int ACCENT_SOLID = 0xFF000000 | ACCENT;
    private static final int RED_ACCENT = 0xFFFF4D5E;
    private static final int HP_VAL_COLOR = 0xFFFF8F98;
    private static final int COL_BG = 0xF20B0B0F;
    private static final int COL_BORDER = 0xFF2E3238;
    private static final int COL_WHITE = 0xFFFFFFFF;
    private static final int COL_GRAY = 0xFFA8B0B8;
    private static final int COL_DIM = 0xFF5C636B;
    private static final int COL_TRACK = 0xFF1A1E24;
    private static final int COL_KNOB_OFF = 0xFF7A828B;
    private static final int COL_SUB_BG = 0xC807070A;
    private static final int COL_HOVER = 0x14FFFFFF;

    // смещения внутри раскрытой панели Aura (относительно subY)
    private static final int GLOW_Y = 4;
    private static final int COLOR_LABEL_Y = 28;
    private static final int SV_Y = 42;
    private static final int HUE_Y = 90;
    private static final int LOWHP_Y = 104;
    private static final int BLINK_Y = 124;
    private static final int THRESH_Y = 150;
    private static final int EXPANDED_AURA_H = 180;

    // смещения внутри раскрытой панели Player Arrows
    private static final int SIZE_Y = 4;
    private static final int RADIUS_Y = 28;
    private static final int EXPANDED_ARROWS_H = 60;

    // режимы перетаскивания
    private static final int DRAG_NONE = 0;
    private static final int DRAG_GLOW = 1;
    private static final int DRAG_BLINK = 2;
    private static final int DRAG_THRESHOLD = 3;
    private static final int DRAG_SIZE = 4;
    private static final int DRAG_RADIUS = 5;
    private static final int DRAG_SV = 6;
    private static final int DRAG_HUE = 7;

    private static final String[] CATEGORIES = {"Visuals", "Combat", "Movement", "HUD", "Misc"};

    private interface BooleanSetter {
        void set(boolean value);
    }

    private record Feature(String label, BooleanSupplier getter, BooleanSetter setter, boolean hasSettings) {}

    private final List<Feature> features = new ArrayList<>();
    private int selectedCategory = 0;
    private int expandedFeatureIndex = -1;
    private int dragMode = DRAG_NONE;

    // HSV-состояние палитры, синхронизируется с config.color
    private float hue;
    private float sat;
    private float val = 1.0f;

    // Панель пересчитывается под размер окна, чтобы влезала при любом GUI-масштабе
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public AethonMenuScreen(Screen parent) {
        super(Text.literal("AethonVisuals"));
    }

    @Override
    protected void init() {
        panelW = Math.min(360, this.width - 12);
        panelH = Math.min(240, this.height - 8);
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        refreshFeatures();
    }

    // ===== Геометрия =====

    private int fx() {
        return panelX + LEFT_W + 16;
    }

    private int trackW() {
        return panelX + panelW - 10 - fx();
    }

    private int fy() {
        return panelY + TITLE_H + 4;
    }

    private int subY() {
        return fy() + ROW_H + 4;
    }

    private int expandedH() {
        if (expandedFeatureIndex < 0 || expandedFeatureIndex >= features.size()) return 0;
        return "Aura".equals(features.get(expandedFeatureIndex).label()) ? EXPANDED_AURA_H : EXPANDED_ARROWS_H;
    }

    private void refreshFeatures() {
        features.clear();
        ModConfig config = ModConfig.get();
        switch (selectedCategory) {
            case 0 -> features.add(new Feature("Aura", () -> config.enabled, v -> config.enabled = v, true));
            case 1 -> { }
            case 2 -> { }
            case 3 -> features.add(new Feature("Player Arrows", () -> config.arrowsEnabled, v -> config.arrowsEnabled = v, true));
            default -> { }
        }
        if (expandedFeatureIndex >= features.size()) {
            expandedFeatureIndex = -1;
        }
    }

    private static boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ===== Отрисовка =====

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        var tr = getTextRenderer();

        // Панель и рамка
        context.fill(panelX, panelY, panelX + panelW, panelY + panelH, COL_BG);
        drawFrame(context, panelX, panelY, panelW, panelH);

        // Заголовок и акцентная линия
        context.drawText(tr, "AethonVisuals", panelX + 12, panelY + 7, COL_WHITE, true);
        context.fill(panelX, panelY + TITLE_H, panelX + panelW, panelY + TITLE_H + 2, 0xB0000000 | ACCENT);

        // Категории слева
        int catY = panelY + TITLE_H + 5;
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = catY + i * ROW_H;
            boolean hovered = inRect(mouseX, mouseY, panelX + 3, y - 3, LEFT_W - 6, ROW_H);
            if (i == selectedCategory || hovered) {
                context.fill(panelX + 3, y - 3, panelX + LEFT_W - 3, y + 15, 0x24000000 | ACCENT);
            }
            if (i == selectedCategory) {
                context.fill(panelX + 3, y - 3, panelX + 5, y + 15, 0xB0000000 | ACCENT);
            }
            int color = (i == selectedCategory) ? COL_WHITE : (hovered ? COL_WHITE : COL_GRAY);
            context.drawText(tr, CATEGORIES[i], panelX + 11, y, color, i == selectedCategory);
        }

        // Вертикальный разделитель
        context.fill(panelX + LEFT_W, panelY + TITLE_H + 5, panelX + LEFT_W + 1, panelY + panelH - 8, COL_BORDER);

        // Раскрытая панель настроек (рисуем до строк, чтобы фон лёг ниже)
        if (expandedFeatureIndex >= 0 && expandedFeatureIndex < features.size()) {
            drawExpanded(context);
        }

        // Строки функций
        for (int i = 0; i < features.size(); i++) {
            Feature f = features.get(i);
            int rowY = fy() + i * ROW_H;
            boolean hovered = inRect(mouseX, mouseY, fx(), rowY - 2, panelX + panelW - 10 - fx(), ROW_H);
            if (hovered) {
                context.fill(fx() - 4, rowY - 2, panelX + panelW - 10, rowY + ROW_H - 2, COL_HOVER);
            }
            context.drawText(tr, f.label(), fx(), rowY, f.getter() != null && f.getter().getAsBoolean() ? COL_WHITE : COL_DIM, true);
            if (f.getter() != null) {
                drawToggle(context, f.getter().getAsBoolean(), panelX + panelW - 10, rowY, ACCENT);
            }
        }
    }

    private void drawExpanded(DrawContext context) {
        ModConfig config = ModConfig.get();
        Feature f = features.get(expandedFeatureIndex);
        int sub = subY();
        int x = fx();

        context.fill(x - 10, sub, panelX + panelW - 10, sub + expandedH(), COL_SUB_BG);
        context.fill(x - 10, sub, x - 8, sub + expandedH(), 0xB0000000 | ACCENT);

        if ("Aura".equals(f.label())) {
            drawSlider(context, "Glow Strength", pct(config.glowStrength), x, sub + GLOW_Y,
                    sliderT(config.glowStrength, 0.1f, 1.0f), COL_WHITE, dragMode == DRAG_GLOW);

            context.drawText(getTextRenderer(), "Color", x, sub + COLOR_LABEL_Y, COL_GRAY, true);
            String hex = String.format("#%06X", config.color & 0xFFFFFF);
            context.drawText(getTextRenderer(), hex,
                    panelX + panelW - 10 - getTextRenderer().getWidth(hex), sub + COLOR_LABEL_Y, COL_WHITE, true);

            drawColorPicker(context, x, sub + SV_Y);
            drawHueBar(context, x, sub + HUE_Y);

            // Образец текущего цвета
            int sx = x + SV_W + 10;
            context.fill(sx, sub + SV_Y, sx + 26, sub + SV_Y + 26, config.color);
            drawFrame(context, sx, sub + SV_Y, 26, 26);

            context.drawText(getTextRenderer(), "Low HP Red Blink", x, sub + LOWHP_Y + 1, COL_GRAY, true);
            drawToggle(context, config.lowHpBlinkEnabled, panelX + panelW - 10, sub + LOWHP_Y + 1, RED_ACCENT);

            drawSlider(context, "Blink Speed", String.format("%.1f", config.blinkSpeed), x, sub + BLINK_Y,
                    sliderT(config.blinkSpeed, 0.5f, 10.0f), COL_WHITE, dragMode == DRAG_BLINK);
            drawSlider(context, "Threshold", Math.round(config.lowHealthThreshold * 20.0f) + " HP", x, sub + THRESH_Y,
                    sliderT(config.lowHealthThreshold, 0.05f, 1.0f), HP_VAL_COLOR, dragMode == DRAG_THRESHOLD);
        } else if ("Player Arrows".equals(f.label())) {
            drawSlider(context, "Size", pct(config.arrowsSize), x, sub + SIZE_Y,
                    sliderT(config.arrowsSize, 0.5f, 3.0f), COL_WHITE, dragMode == DRAG_SIZE);
            drawSlider(context, "Radius", pct(config.arrowsRadius), x, sub + RADIUS_Y,
                    sliderT(config.arrowsRadius, 0.4f, 1.5f), COL_WHITE, dragMode == DRAG_RADIUS);
        }
    }

    private void drawSlider(DrawContext context, String label, String value, int x, int y, float t, int valueColor, boolean active) {
        var tr = getTextRenderer();
        context.drawText(tr, label, x, y, COL_GRAY, true);
        int vw = tr.getWidth(value);
        context.drawText(tr, value, panelX + panelW - 10 - vw, y, active ? ACCENT_SOLID : valueColor, true);

        int ty = y + 12;
        int w = trackW();
        context.fill(x, ty, x + w, ty + 5, COL_TRACK);
        int kx = x + (int) (t * (w - 5));
        int fillPart = active ? ACCENT_SOLID : 0xC0000000 | ACCENT;
        context.fill(x, ty, kx + 2, ty + 5, fillPart);
        // свечение вокруг ручки и сама ручка
        context.fill(kx - 4, ty - 5, kx + 9, ty + 10, 0x33000000 | ACCENT);
        context.fill(kx, ty - 3, kx + 5, ty + 8, ACCENT_SOLID);
    }

    private void drawToggle(DrawContext context, boolean on, int rightX, int y, int accent) {
        int x = rightX - 22;
        if (on) {
            context.fill(x - 2, y - 1, x + 24, y + 10, 0x18000000 | accent);
        }
        context.fill(x, y, x + 22, y + 9, on ? 0xA0000000 | accent : COL_TRACK);
        int kx = on ? x + 12 : x + 1;
        context.fill(kx, y + 1, kx + 9, y + 8, on ? COL_WHITE : COL_KNOB_OFF);
    }

    private void drawColorPicker(DrawContext context, int x, int y) {
        // Квадрат насыщенность/яркость: горизонтальный градиент оттенка, белая и чёрная маски сверху
        int cols = 16;
        int rows = 11;
        for (int i = 0; i < cols; i++) {
            float s = i / (float) (cols - 1);
            int base = hsvToRgb(hue, s, 1.0f);
            int sx = x + i * SV_W / cols;
            int ex = x + (i + 1) * SV_W / cols;
            context.fill(sx, y, ex, y + SV_H, 0xFF000000 | base);
            int whiteAlpha = Math.round(255.0f * (1.0f - s));
            if (whiteAlpha > 0) {
                context.fill(sx, y, ex, y + SV_H, (whiteAlpha << 24) | 0x00FFFFFF);
            }
        }
        for (int j = 0; j < rows; j++) {
            float v = 1.0f - j / (float) (rows - 1);
            int blackAlpha = Math.round(255.0f * (1.0f - v));
            if (blackAlpha > 0) {
                int sy = y + j * SV_H / rows;
                int ey = y + (j + 1) * SV_H / rows;
                context.fill(x, sy, x + SV_W, ey, blackAlpha << 24);
            }
        }
        drawFrame(context, x, y, SV_W, SV_H);

        // Курсор выбора
        int cx = x + (int) (sat * (SV_W - 1));
        int cy = y + (int) ((1.0f - val) * (SV_H - 1));
        context.fill(cx - 3, cy - 3, cx + 4, cy + 4, 0xFF000000);
        context.fill(cx - 2, cy - 2, cx + 3, cy + 3, COL_WHITE);
    }

    private void drawHueBar(DrawContext context, int x, int y) {
        int segs = 12;
        for (int i = 0; i < segs; i++) {
            float h = i / (float) segs;
            int c = hsvToRgb(h, 1.0f, 1.0f);
            context.fill(x + i * SV_W / segs, y, x + (i + 1) * SV_W / segs, y + 8, 0xFF000000 | c);
        }
        drawFrame(context, x, y, SV_W, 8);
        int hx = x + (int) (hue * (SV_W - 1));
        context.fill(hx - 2, y - 1, hx + 3, y + 9, 0xFF000000);
        context.fill(hx - 1, y, hx + 2, y + 8, COL_WHITE);
    }

    private void drawFrame(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + 1, COL_BORDER);
        context.fill(x, y + h - 1, x + w, y + h, COL_BORDER);
        context.fill(x, y, x + 1, y + h, COL_BORDER);
        context.fill(x + w - 1, y, x + w, y + h, COL_BORDER);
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
        float t = MathHelper.clamp((mx - fx()) / (float) trackW(), 0.0f, 1.0f);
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
        sat = MathHelper.clamp((mx - fx()) / (float) SV_W, 0.0f, 1.0f);
        val = MathHelper.clamp(1.0f - (my - (subY() + SV_Y)) / (float) SV_H, 0.0f, 1.0f);
        config.color = 0xFF000000 | hsvToRgb(hue, sat, val);
    }

    private void applyHue(int mx) {
        ModConfig config = ModConfig.get();
        hue = MathHelper.clamp((mx - fx()) / (float) SV_W, 0.0f, 1.0f);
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

        // Клик мимо панели — закрыть меню
        if (mx < panelX || mx > panelX + panelW || my < panelY || my > panelY + panelH) {
            close();
            return true;
        }

        ModConfig config = ModConfig.get();

        // Категории (ЛКМ)
        if (button == 0) {
            int catY = panelY + TITLE_H + 5;
            for (int i = 0; i < CATEGORIES.length; i++) {
                int y = catY + i * ROW_H;
                if (inRect(mx, my, panelX + 3, y - 3, LEFT_W - 6, ROW_H)) {
                    if (selectedCategory != i) {
                        selectedCategory = i;
                        expandedFeatureIndex = -1;
                        refreshFeatures();
                    }
                    return true;
                }
            }
        }

        // Элементы раскрытой панели настроек (ЛКМ)
        if (expandedFeatureIndex >= 0 && expandedFeatureIndex < features.size()) {
            Feature f = features.get(expandedFeatureIndex);
            int sub = subY();
            if ("Aura".equals(f.label()) && button == 0) {
                if (inRect(mx, my, fx(), sub + GLOW_Y - 2, trackW(), 24)) {
                    dragMode = DRAG_GLOW;
                    applySlider(DRAG_GLOW, mx);
                    return true;
                }
                if (inRect(mx, my, fx(), sub + SV_Y, SV_W, SV_H)) {
                    dragMode = DRAG_SV;
                    applyPicker(mx, my);
                    return true;
                }
                if (inRect(mx, my, fx(), sub + HUE_Y - 2, SV_W, 12)) {
                    dragMode = DRAG_HUE;
                    applyHue(mx);
                    return true;
                }
                if (inRect(mx, my, fx(), sub + LOWHP_Y - 3, trackW(), 22)) {
                    config.lowHpBlinkEnabled = !config.lowHpBlinkEnabled;
                    ModConfig.save();
                    return true;
                }
                if (inRect(mx, my, fx(), sub + BLINK_Y - 2, trackW(), 24)) {
                    dragMode = DRAG_BLINK;
                    applySlider(DRAG_BLINK, mx);
                    return true;
                }
                if (inRect(mx, my, fx(), sub + THRESH_Y - 2, trackW(), 24)) {
                    dragMode = DRAG_THRESHOLD;
                    applySlider(DRAG_THRESHOLD, mx);
                    return true;
                }
            } else if ("Player Arrows".equals(f.label()) && button == 0) {
                if (inRect(mx, my, fx(), sub + SIZE_Y - 2, trackW(), 24)) {
                    dragMode = DRAG_SIZE;
                    applySlider(DRAG_SIZE, mx);
                    return true;
                }
                if (inRect(mx, my, fx(), sub + RADIUS_Y - 2, trackW(), 24)) {
                    dragMode = DRAG_RADIUS;
                    applySlider(DRAG_RADIUS, mx);
                    return true;
                }
            }
        }

        // Строки функций: ЛКМ — вкл/выкл, ПКМ — настройки
        if (button == 0 || button == 1) {
            for (int i = 0; i < features.size(); i++) {
                Feature f = features.get(i);
                int rowY = fy() + i * ROW_H;
                if (inRect(mx, my, fx(), rowY - 2, panelX + panelW - 10 - fx(), ROW_H)) {
                    if (button == 0 && f.getter() != null) {
                        f.setter().set(!f.getter().getAsBoolean());
                        ModConfig.save();
                        return true;
                    }
                    if (button == 1 && f.hasSettings) {
                        expandedFeatureIndex = (expandedFeatureIndex == i) ? -1 : i;
                        if (expandedFeatureIndex == i) {
                            syncPickerFromConfig();
                        }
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
