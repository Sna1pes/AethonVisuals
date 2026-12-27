package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class AethonMenuScreen extends Screen {

    private static final int PANEL_W = 360;
    private static final int PANEL_H = 240;
    private static final int LEFT_W = 100;
    private static final int TITLE_H = 26;
    private static final int ROW_H = 22;
    private static final int SUB_ROW_H = 18;

    private static final int COL_BG = 0xEE0C0C0C;
    private static final int COL_BORDER = 0xFF3A3A3A;
    private static final int COL_DIVIDER = 0xFF4A4A4A;
    private static final int COL_WHITE = 0xFFFFFFFF;
    private static final int COL_GRAY = 0xFFAAAAAA;
    private static final int COL_DIM = 0xFF666666;
    private static final int COL_SELECT_BG = 0x40FFFFFF;
    private static final int COL_SUB_BG = 0xB2000000;

    private static final String[] CATEGORIES = {"Visuals", "Combat", "Movement", "HUD", "Misc"};
    private static final int[] PALETTE = {0xFF5555, 0x55FF55, 0x5555FF, 0xFFFF55, 0xFF55FF, 0x55FFFF, 0xFFFFFF, 0xFFAA00};
    private static final String[] PALETTE_NAMES = {"Red", "Green", "Blue", "Yellow", "Magenta", "Cyan", "White", "Orange"};

    private interface BooleanSetter {
        void set(boolean value);
    }

    private record Feature(String label, BooleanSupplier getter, BooleanSetter setter, boolean hasSettings) {}

    private final List<Feature> features = new ArrayList<>();
    private int selectedCategory = 0;
    private int expandedFeatureIndex = -1;

    private int panelX;
    private int panelY;

    public AethonMenuScreen(Screen parent) {
        super(Text.literal("AethonVisuals"));
    }

    @Override
    protected void init() {
        panelX = (this.width - PANEL_W) / 2;
        panelY = (this.height - PANEL_H) / 2;
        refreshFeatures();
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

    private int[] computeRowPositions() {
        int[] ys = new int[features.size()];
        int y = panelY + TITLE_H + 6;
        for (int i = 0; i < features.size(); i++) {
            ys[i] = y;
            y += ROW_H;
            if (expandedFeatureIndex == i) {
                y += getExpandedHeight();
            }
        }
        return ys;
    }

    private int getExpandedHeight() {
        if (expandedFeatureIndex < 0 || expandedFeatureIndex >= features.size()) return 0;
        String label = features.get(expandedFeatureIndex).label();
        if ("Aura".equals(label)) return SUB_ROW_H * 5 + 8;
        if ("Player Arrows".equals(label)) return SUB_ROW_H * 2 + 8;
        return SUB_ROW_H + 8;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        // Панель и рамка
        context.fill(panelX, panelY, panelX + PANEL_W, panelY + PANEL_H, COL_BG);
        context.fill(panelX, panelY, panelX + PANEL_W, panelY + 1, COL_BORDER);
        context.fill(panelX, panelY + PANEL_H - 1, panelX + PANEL_W, panelY + PANEL_H, COL_BORDER);
        context.fill(panelX, panelY, panelX + 1, panelY + PANEL_H, COL_BORDER);
        context.fill(panelX + PANEL_W - 1, panelY, panelX + PANEL_W, panelY + PANEL_H, COL_BORDER);

        // Заголовок и черта под ним
        context.drawText(this.getTextRenderer(), "AethonVisuals", panelX + 12, panelY + 8, COL_WHITE, true);
        context.fill(panelX + 5, panelY + TITLE_H, panelX + PANEL_W - 5, panelY + TITLE_H + 1, COL_DIVIDER);

        // Категории слева
        int catY = panelY + TITLE_H + 8;
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = catY + i * ROW_H;
            if (i == selectedCategory) {
                context.fill(panelX + 4, y - 2, panelX + LEFT_W - 4, y + 14, COL_SELECT_BG);
            }
            int color = (i == selectedCategory) ? COL_WHITE : COL_GRAY;
            context.drawText(this.getTextRenderer(), CATEGORIES[i], panelX + 12, y, color, true);
        }

        // Вертикальная черта
        int divX = panelX + LEFT_W;
        context.fill(divX, panelY + TITLE_H + 4, divX + 1, panelY + PANEL_H - 4, COL_DIVIDER);

        // Функции справа
        int fx = panelX + LEFT_W + 14;
        int[] ys = computeRowPositions();
        for (int i = 0; i < features.size(); i++) {
            Feature f = features.get(i);
            int rowY = ys[i];

            context.drawText(this.getTextRenderer(), f.label(), fx, rowY, f.getter() != null ? COL_WHITE : COL_DIM, true);

            if (f.getter() != null) {
                boolean on = f.getter().getAsBoolean();
                String status = on ? "ON" : "OFF";
                int statusWidth = this.getTextRenderer().getWidth(status);
                int statusColor = on ? COL_WHITE : COL_GRAY;
                context.drawText(this.getTextRenderer(), status, panelX + PANEL_W - 12 - statusWidth, rowY, statusColor, true);
            }

            if (expandedFeatureIndex == i) {
                drawExpanded(context, f, fx, rowY + ROW_H);
            }
        }
    }

    private void drawExpanded(DrawContext context, Feature f, int fx, int subY) {
        ModConfig config = ModConfig.get();
        int subH = getExpandedHeight();
        context.fill(fx - 6, subY, panelX + PANEL_W - 8, subY + subH, COL_SUB_BG);
        context.fill(fx - 6, subY, fx - 5, subY + subH, COL_DIVIDER);

        int row1 = subY + 4;
        int row2 = row1 + SUB_ROW_H;
        int row3 = row2 + SUB_ROW_H;
        int row4 = row3 + SUB_ROW_H;
        int row5 = row4 + SUB_ROW_H;

        if ("Aura".equals(f.label())) {
            // Glow Strength
            context.drawText(this.getTextRenderer(), "Glow Strength", fx, row1, COL_GRAY, true);
            String val = Math.round(config.glowStrength * 100) + "%";
            context.drawText(this.getTextRenderer(), val, panelX + PANEL_W - 60 - this.getTextRenderer().getWidth(val), row1, COL_WHITE, true);
            drawMiniButton(context, btnMinusX(), row1 - 2, "-");
            drawMiniButton(context, btnPlusX(), row1 - 2, "+");

            // Color
            context.drawText(this.getTextRenderer(), "Color", fx, row2, COL_GRAY, true);
            String cname = colorName(config.color & 0xFFFFFF);
            context.drawText(this.getTextRenderer(), cname, panelX + PANEL_W - 60 - this.getTextRenderer().getWidth(cname), row2, COL_WHITE, true);
            context.fill(panelX + PANEL_W - 54, row2 - 2, panelX + PANEL_W - 42, row2 + 10, 0xFF000000 | (config.color & 0xFFFFFF));

            // Low HP Red Blink
            context.drawText(this.getTextRenderer(), "Low HP Red Blink", fx, row3, COL_GRAY, true);
            String blink = config.lowHpBlinkEnabled ? "ON" : "OFF";
            int blinkW = this.getTextRenderer().getWidth(blink);
            context.drawText(this.getTextRenderer(), blink, panelX + PANEL_W - 12 - blinkW, row3, config.lowHpBlinkEnabled ? COL_WHITE : COL_GRAY, true);

            // Blink Speed
            context.drawText(this.getTextRenderer(), "Blink Speed", fx, row4, COL_GRAY, true);
            String spd = String.format("%.1f", config.blinkSpeed);
            context.drawText(this.getTextRenderer(), spd, panelX + PANEL_W - 60 - this.getTextRenderer().getWidth(spd), row4, COL_WHITE, true);
            drawMiniButton(context, btnMinusX(), row4 - 2, "-");
            drawMiniButton(context, btnPlusX(), row4 - 2, "+");

            // Threshold
            context.drawText(this.getTextRenderer(), "Threshold", fx, row5, COL_GRAY, true);
            String val2 = Math.round(config.lowHealthThreshold * 100) + "%";
            context.drawText(this.getTextRenderer(), val2, panelX + PANEL_W - 60 - this.getTextRenderer().getWidth(val2), row5, COL_WHITE, true);
            drawMiniButton(context, btnMinusX(), row5 - 2, "-");
            drawMiniButton(context, btnPlusX(), row5 - 2, "+");
        } else if ("Player Arrows".equals(f.label())) {
            // Size
            context.drawText(this.getTextRenderer(), "Size", fx, row1, COL_GRAY, true);
            String val = Math.round(config.arrowsSize * 100) + "%";
            context.drawText(this.getTextRenderer(), val, panelX + PANEL_W - 60 - this.getTextRenderer().getWidth(val), row1, COL_WHITE, true);
            drawMiniButton(context, btnMinusX(), row1 - 2, "-");
            drawMiniButton(context, btnPlusX(), row1 - 2, "+");

            // Radius
            context.drawText(this.getTextRenderer(), "Radius", fx, row2, COL_GRAY, true);
            String val2 = Math.round(config.arrowsRadius * 100) + "%";
            context.drawText(this.getTextRenderer(), val2, panelX + PANEL_W - 60 - this.getTextRenderer().getWidth(val2), row2, COL_WHITE, true);
            drawMiniButton(context, btnMinusX(), row2 - 2, "-");
            drawMiniButton(context, btnPlusX(), row2 - 2, "+");
        }
    }

    private void drawMiniButton(DrawContext context, int x, int y, String sign) {
        context.fill(x, y, x + 14, y + 13, COL_BORDER);
        context.drawText(this.getTextRenderer(), sign, x + 5, y + 3, COL_WHITE, true);
    }

    private int btnMinusX() {
        return panelX + PANEL_W - 8 - 34;
    }

    private int btnPlusX() {
        return panelX + PANEL_W - 8 - 16;
    }

    private static int nextColor(int current) {
        for (int i = 0; i < PALETTE.length; i++) {
            if (PALETTE[i] == current) {
                return PALETTE[(i + 1) % PALETTE.length];
            }
        }
        return PALETTE[0];
    }

    private static String colorName(int rgb) {
        for (int i = 0; i < PALETTE.length; i++) {
            if (PALETTE[i] == rgb) return PALETTE_NAMES[i];
        }
        return "Custom";
    }

    private static float clampF(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();
        int button = click.button();

        // Клик мимо панели — закрыть меню
        if (mx < panelX || mx > panelX + PANEL_W || my < panelY || my > panelY + PANEL_H) {
            close();
            return true;
        }

        ModConfig config = ModConfig.get();

        // Категории (ЛКМ)
        if (button == 0) {
            int catY = panelY + TITLE_H + 8;
            for (int i = 0; i < CATEGORIES.length; i++) {
                int y = catY + i * ROW_H;
                if (mx >= panelX && mx < panelX + LEFT_W && my >= y - 2 && my < y + 14) {
                    if (selectedCategory != i) {
                        selectedCategory = i;
                        expandedFeatureIndex = -1;
                        refreshFeatures();
                    }
                    return true;
                }
            }
        }

        // Строки функций: ЛКМ — вкл/выкл, ПКМ — настройки
        int fx = panelX + LEFT_W + 14;
        int[] ys = computeRowPositions();
        for (int i = 0; i < features.size(); i++) {
            Feature f = features.get(i);
            int rowY = ys[i];
            if (my < rowY - 2 || my >= rowY + ROW_H) continue;
            if (mx < fx || mx >= panelX + PANEL_W - 8) continue;

            if (button == 0 && f.getter() != null) {
                f.setter().set(!f.getter().getAsBoolean());
                ModConfig.save();
                return true;
            }
            if (button == 1) {
                if (f.hasSettings) {
                    expandedFeatureIndex = (expandedFeatureIndex == i) ? -1 : i;
                }
                return true;
            }
        }

        // Элементы раскрытой панели настроек (ЛКМ)
        if (button == 0 && expandedFeatureIndex >= 0 && expandedFeatureIndex < features.size()) {
            Feature f = features.get(expandedFeatureIndex);
            int subY = ys[expandedFeatureIndex] + ROW_H;
            int row1 = subY + 4;
            int row2 = row1 + SUB_ROW_H;

            boolean inMinus = mx >= btnMinusX() && mx < btnMinusX() + 14;
            boolean inPlus = mx >= btnPlusX() && mx < btnPlusX() + 14;
            boolean inValue = mx >= panelX + PANEL_W - 60 && mx < panelX + PANEL_W - 8;
            boolean inMinusRow1 = inMinus && my >= row1 - 2 && my < row1 + 12;
            boolean inPlusRow1 = inPlus && my >= row1 - 2 && my < row1 + 12;
            boolean inMinusRow2 = inMinus && my >= row2 - 2 && my < row2 + 12;
            boolean inPlusRow2 = inPlus && my >= row2 - 2 && my < row2 + 12;

            if ("Aura".equals(f.label())) {
                int row3 = row2 + SUB_ROW_H;
                int row4 = row3 + SUB_ROW_H;
                int row5 = row4 + SUB_ROW_H;
                boolean inMinusRow4 = inMinus && my >= row4 - 2 && my < row4 + 12;
                boolean inPlusRow4 = inPlus && my >= row4 - 2 && my < row4 + 12;
                boolean inMinusRow5 = inMinus && my >= row5 - 2 && my < row5 + 12;
                boolean inPlusRow5 = inPlus && my >= row5 - 2 && my < row5 + 12;

                if (inMinusRow1) {
                    config.glowStrength = clampF(config.glowStrength - 0.05f, 0.1f, 1.0f);
                    ModConfig.save();
                    return true;
                }
                if (inPlusRow1) {
                    config.glowStrength = clampF(config.glowStrength + 0.05f, 0.1f, 1.0f);
                    ModConfig.save();
                    return true;
                }
                boolean inSwatch = mx >= panelX + PANEL_W - 54 && mx < panelX + PANEL_W - 42;
                if (my >= row2 - 2 && my < row2 + 12 && (inValue || inSwatch)) {
                    config.color = 0xFF000000 | nextColor(config.color & 0xFFFFFF);
                    ModConfig.save();
                    return true;
                }
                if (my >= row3 - 2 && my < row3 + 12 && mx >= fx && mx < panelX + PANEL_W - 8) {
                    config.lowHpBlinkEnabled = !config.lowHpBlinkEnabled;
                    ModConfig.save();
                    return true;
                }
                if (inMinusRow4) {
                    config.blinkSpeed = clampF(config.blinkSpeed - 0.5f, 0.5f, 10.0f);
                    ModConfig.save();
                    return true;
                }
                if (inPlusRow4) {
                    config.blinkSpeed = clampF(config.blinkSpeed + 0.5f, 0.5f, 10.0f);
                    ModConfig.save();
                    return true;
                }
                if (inMinusRow5) {
                    config.lowHealthThreshold = clampF(config.lowHealthThreshold - 0.05f, 0.05f, 0.95f);
                    ModConfig.save();
                    return true;
                }
                if (inPlusRow5) {
                    config.lowHealthThreshold = clampF(config.lowHealthThreshold + 0.05f, 0.05f, 0.95f);
                    ModConfig.save();
                    return true;
                }
                if (my >= row1 - 2 && my < row5 + 12 && mx >= fx && mx < panelX + PANEL_W - 8) {
                    return true;
                }
            } else if ("Player Arrows".equals(f.label())) {
                if (inMinusRow1) {
                    config.arrowsSize = clampF(config.arrowsSize - 0.25f, 0.5f, 3.0f);
                    ModConfig.save();
                    return true;
                }
                if (inPlusRow1) {
                    config.arrowsSize = clampF(config.arrowsSize + 0.25f, 0.5f, 3.0f);
                    ModConfig.save();
                    return true;
                }
                if (inMinusRow2) {
                    config.arrowsRadius = clampF(config.arrowsRadius - 0.1f, 0.4f, 1.5f);
                    ModConfig.save();
                    return true;
                }
                if (inPlusRow2) {
                    config.arrowsRadius = clampF(config.arrowsRadius + 0.1f, 0.4f, 1.5f);
                    ModConfig.save();
                    return true;
                }
                if (my >= row1 - 2 && my < row2 + 12 && mx >= fx && mx < panelX + PANEL_W - 8) {
                    return true;
                }
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
