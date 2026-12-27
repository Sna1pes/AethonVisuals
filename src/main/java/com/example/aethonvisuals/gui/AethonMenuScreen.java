package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.EditBox;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class AethonMenuScreen extends Screen {

    private static final int COL_GAP = 4;
    private static final int ROW_H = 15;
    private static final int SEARCH_H = 16;

    private static final int ACCENT = 0xFF55FFFF;
    private static final int FG = 0xFFE0E0E8;
    private static final int FG_DIM = 0xFF9A9AA4;
    private static final int BG = 0xF0101018;
    private static final int ROW_BG = 0xFF232330;
    private static final int ROW_BG_ON = 0xFF2E3A4A;
    private static final int BORDER = 0xFF3A3A46;
    private static final int HEAD_BG = 0xFF1A1A24;

    private static final int POPUP_W = 160;
    private static final int SQ = 48;
    private static final int CELLS = 12;

    private static final String[] CATEGORIES = {"Combat", "Movement", "Render", "Player", "Misc"};

    private final Screen parent;
    private final List<List<Feature>> columns = new ArrayList<>();

    private int colW = 90;
    private int panelW = 480;
    private int centerX, top;

    private EditBox searchBox;
    private String filter = "";

    private Feature popupFeature = null;
    private int popupX, popupY, popupH;
    private final List<Slider> popupSliders = new ArrayList<>();

    private float hue = 0.55f, sat = 1f, val = 1f;
    private int swatchX, swatchY, hueX, hueY;

    private char dragging = ' ';
    private Slider activeSlider = null;

    public AethonMenuScreen() {
        this(null);
    }

    public AethonMenuScreen(Screen parent) {
        super(Text.literal("Aethon Visuals"));
        this.parent = parent;
    }

    @Override
    public void init() {
        int w = this.width;
        colW = Math.max(70, (w - 32 - COL_GAP * 4) / 5);
        panelW = colW * 5 + COL_GAP * 4;
        centerX = (w - panelW) / 2;
        top = Math.max(8, (this.height - 220) / 2);

        buildColumns();

        searchBox = new EditBox(this.textRenderer, centerX, top + 224, panelW, SEARCH_H, Text.literal("Search"));
        searchBox.setMaxLength(32);
        searchBox.setPlaceholder(Text.literal("Поиск по модулям"));
        searchBox.setChangedListener(s -> filter = s.toLowerCase());
        this.addSelectableChild(searchBox);
    }

    private void buildColumns() {
        columns.clear();
        for (int i = 0; i < CATEGORIES.length; i++) columns.add(new ArrayList<>());

        ModConfig c = ModConfig.get();

        columns.get(0).add(new Feature("Kill Aura", () -> false, v -> {}, false));
        columns.get(0).add(new Feature("Criticals", () -> false, v -> {}, false));
        columns.get(0).add(new Feature("Aim Assist", () -> false, v -> {}, false));
        columns.get(0).add(new Feature("Reach", () -> false, v -> {}, false));

        columns.get(1).add(new Feature("No Delay", () -> c.noDelayEnabled, v -> c.noDelayEnabled = v, false));
        columns.get(1).add(new Feature("Sprint", () -> false, v -> {}, false));
        columns.get(1).add(new Feature("Speed", () -> false, v -> {}, false));
        columns.get(1).add(new Feature("Fly", () -> false, v -> {}, false));

        columns.get(2).add(new Feature("China Hat", () -> c.chinaHatEnabled, v -> c.chinaHatEnabled = v, true));
        columns.get(2).add(new Feature("Entity Box", () -> c.entityBoxEnabled, v -> c.entityBoxEnabled = v, false));
        columns.get(2).add(new Feature("Full Bright", () -> c.fullBrightEnabled, v -> c.fullBrightEnabled = v, false));
        columns.get(2).add(new Feature("Item Physic", () -> c.itemPhysicsEnabled, v -> c.itemPhysicsEnabled = v, false));
        columns.get(2).add(new Feature("Interface", () -> c.interfaceEnabled, v -> c.interfaceEnabled = v, false));

        columns.get(3).add(new Feature("Player Arrows", () -> c.arrowsEnabled, v -> c.arrowsEnabled = v, true));

        columns.get(4).add(new Feature("HUD", () -> true, v -> {}, false));
        columns.get(4).add(new Feature("Watermark", () -> true, v -> {}, false));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        context.fill(centerX - 4, top - 4, centerX + panelW + 4, top + 208 + SEARCH_H + 8, BG);

        drawBorder(context, centerX, top, panelW, 208, BORDER);

        for (int i = 0; i < columns.size(); i++) {
            renderColumn(context, i, mouseX, mouseY);
        }

        if (popupFeature != null) {
            renderPopup(context, mouseX, mouseY);
        }
    }

    private void renderColumn(DrawContext context, int idx, int mouseX, int mouseY) {
        int cx = centerX + idx * (colW + COL_GAP);

        drawBorder(context, cx, top, colW, 208, BORDER);
        context.fill(cx + 1, top + 1, cx + colW - 1, top + 13, HEAD_BG);
        context.drawText(this.textRenderer, CATEGORIES[idx], cx + 6, top + 3, ACCENT, false);

        int y = top + 17;
        for (Feature f : columns.get(idx)) {
            if (!f.matches(filter)) continue;
            boolean on = f.get.get();
            boolean hover = inBox(mouseX, mouseY, cx + 2, y, colW - 4, ROW_H);

            context.fill(cx + 2, y, cx + colW - 2, y + ROW_H, on ? ROW_BG_ON : ROW_BG);
            if (hover) context.fill(cx + 2, y, cx + colW - 2, y + ROW_H, 0x33FFFFFF);

            int boxY = y + (ROW_H - 8) / 2;
            drawBorder(context, cx + 5, boxY, 8, 8, on ? ACCENT : FG_DIM);
            if (on) context.fill(cx + 7, boxY + 2, cx + 9, boxY + 4, ACCENT);

            context.drawText(this.textRenderer, f.name, cx + 16, y + 4, on ? FG : FG_DIM, false);
            if (f.hasPopup) context.drawText(this.textRenderer, "...", cx + colW - 13, y + 4, FG_DIM, false);

            y += ROW_H + 2;
        }
    }

    private void renderPopup(DrawContext context, int mouseX, int mouseY) {
        layoutSliders();

        drawBorder(context, popupX, popupY, POPUP_W, popupH, ACCENT);
        context.fill(popupX + 1, popupY + 1, popupX + POPUP_W - 1, popupY + 13, HEAD_BG);
        context.drawText(this.textRenderer, popupFeature.name, popupX + 6, popupY + 3, FG, false);
        context.drawText(this.textRenderer, "X", popupX + POPUP_W - 11, popupY + 3, FG_DIM, false);

        for (Slider s : popupSliders) {
            context.drawText(this.textRenderer, s.label + ": " + s.display(), popupX + 8, (int) s.y - 9, FG, false);
            context.fill((int) s.x, (int) s.y, (int) (s.x + s.w), (int) (s.y + s.h), 0xFF2A2A36);
            float n = s.norm();
            context.fill((int) s.x, (int) s.y, (int) (s.x + s.w * n), (int) (s.y + s.h), ACCENT);
            int kx = (int) (s.x + s.w * n);
            drawBorder(context, kx - 2, (int) s.y - 1, 4, (int) s.h + 2, 0xFFFFFFFF);
        }

        renderPalette(context);
        drawSwatch(context, popupX + 8, swatchY + SQ + 6, currentColor());
    }

    private void renderPalette(DrawContext context) {
        float cell = SQ / (float) CELLS;

        for (int i = 0; i < CELLS; i++) {
            for (int j = 0; j < CELLS; j++) {
                int x0 = swatchX + (int) (i * cell);
                int y0 = swatchY + (int) (j * cell);
                int x1 = swatchX + (int) ((i + 1) * cell);
                int y1 = swatchY + (int) ((j + 1) * cell);
                context.fill(x0, y0, x1, y1, hsvToRgb(hue, i / (float) CELLS, 1 - j / (float) CELLS));
            }
        }

        int cursorX = swatchX + (int) (sat * SQ);
        int cursorY = swatchY + (int) ((1 - val) * SQ);
        drawBorder(context, cursorX - 2, cursorY - 2, 5, 5, 0xFFFFFFFF);

        for (int i = 0; i < CELLS; i++) {
            int x0 = hueX + (int) (i * cell);
            int x1 = hueX + (int) ((i + 1) * cell);
            context.fill(x0, hueY, x1, hueY + SQ, hsvToRgb(i / (float) CELLS, 1, 1));
        }

        int hyp = hueY + (int) (hue * SQ);
        drawBorder(context, hueX - 1, hyp - 1, 10, 3, 0xFFFFFFFF);
    }

    private void layoutSliders() {
        int sy = popupY + 18;
        for (Slider s : popupSliders) {
            s.x = popupX + 8;
            s.w = POPUP_W - 16;
            s.y = sy + 10;
            s.h = 8;
            sy += 18;
        }
        swatchX = popupX + 8;
        swatchY = sy + 4;
        hueX = swatchX + SQ + 5;
        hueY = swatchY;
    }

    private void openPopup(Feature f, int colX, int rowY) {
        popupFeature = f;
        popupSliders.clear();
        ModConfig c = ModConfig.get();
        if (f.name.equals("Player Arrows")) {
            popupSliders.add(new Slider("Size", 0.5, 3.0, () -> c.arrowsSize, v -> c.arrowsSize = v));
            popupSliders.add(new Slider("Radius", 0.4, 1.5, () -> c.arrowsRadius, v -> c.arrowsRadius = v));
        }
        popupH = 20 + popupSliders.size() * 18 + SQ + 16;

        float[] hsv = rgbToHsv(currentColor());
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];

        popupX = colX + colW + 4;
        popupY = rowY;
        if (popupX + POPUP_W > this.width - 4) popupX = colX - POPUP_W - 4;
        if (popupY + popupH > this.height - 4) popupY = this.height - popupH - 4;
        if (popupY < 4) popupY = 4;
    }

    private void closePopup() {
        popupFeature = null;
        popupSliders.clear();
        activeSlider = null;
        dragging = ' ';
    }

    private int currentColor() {
        ModConfig c = ModConfig.get();
        if (popupFeature != null && popupFeature.name.equals("China Hat")) return c.chinaHatColor;
        return c.arrowsColor;
    }

    private void setCurrentColor(int color) {
        ModConfig c = ModConfig.get();
        if (popupFeature != null && popupFeature.name.equals("China Hat")) c.chinaHatColor = color;
        else c.arrowsColor = color;
        ModConfig.save();
    }

    private void updateSV(double mx, double my) {
        sat = clamp01((float) ((mx - swatchX) / SQ));
        val = 1 - clamp01((float) ((my - swatchY) / SQ));
        setCurrentColor(hsvToRgb(hue, sat, val));
    }

    private void updateHue(double my) {
        hue = clamp01((float) ((my - hueY) / SQ)) * 0.999f;
        setCurrentColor(hsvToRgb(hue, sat, val));
    }

    private static float clamp01(float v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    private static int hsvToRgb(float h, float s, float v) {
        h = (h % 1f + 1f) % 1f;
        s = clamp01(s);
        v = clamp01(v);
        int hi = (int) (h * 6);
        float f = h * 6 - hi;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        float r, g, b;
        if (hi == 0) { r = v; g = t; b = p; }
        else if (hi == 1) { r = q; g = v; b = p; }
        else if (hi == 2) { r = p; g = v; b = t; }
        else if (hi == 3) { r = p; g = q; b = v; }
        else if (hi == 4) { r = t; g = p; b = v; }
        else { r = v; g = p; b = q; }
        int ri = (int) (r * 255);
        int gi = (int) (g * 255);
        int bi = (int) (b * 255);
        return 0xFF000000 | (ri << 16) | (gi << 8) | bi;
    }

    private static float[] rgbToHsv(int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h = 0;
        if (d > 0) {
            if (max == r) h = ((g - b) / d) % 6f;
            else if (max == g) h = (b - r) / d + 2f;
            else h = (r - g) / d + 4f;
            h /= 6f;
            if (h < 0) h += 1f;
        }
        float s = max <= 0 ? 0 : d / max;
        return new float[]{h, s, max};
    }

    private static boolean inBox(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y + 1, x + 1, y + h - 1, color);
        context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private void drawSwatch(DrawContext context, int x, int y, int color) {
        drawBorder(context, x, y, 18, 10, BORDER);
        context.fill(x + 1, y + 1, x + 17, y + 9, color);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (popupFeature != null) {
            if (inBox(mouseX, mouseY, popupX + POPUP_W - 14, popupY, 14, 13)) {
                closePopup();
                return true;
            }
            if (inBox(mouseX, mouseY, swatchX, swatchY, SQ, SQ)) {
                updateSV(mouseX, mouseY);
                dragging = 'S';
                return true;
            }
            if (inBox(mouseX, mouseY, hueX, hueY, 10, SQ)) {
                updateHue(mouseY);
                dragging = 'H';
                return true;
            }
            for (Slider s : popupSliders) {
                if (inBox(mouseX, mouseY, s.x, s.y - 10, s.w, s.h + 12)) {
                    s.setNorm((mouseX - s.x) / s.w);
                    activeSlider = s;
                    dragging = 'L';
                    return true;
                }
            }
            if (!inBox(mouseX, mouseY, popupX, popupY, POPUP_W, popupH)) {
                closePopup();
            }
            return true;
        }

        for (int i = 0; i < columns.size(); i++) {
            int cx = centerX + i * (colW + COL_GAP);
            int y = top + 17;
            for (Feature f : columns.get(i)) {
                if (!f.matches(filter)) continue;
                if (inBox(mouseX, mouseY, cx + 2, y, colW - 4, ROW_H)) {
                    if (f.hasPopup && mouseX > cx + colW - 18) {
                        openPopup(f, cx, y);
                    } else {
                        f.set.accept(!f.get.get());
                        ModConfig.save();
                    }
                    return true;
                }
                y += ROW_H + 2;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (popupFeature != null && dragging == 'S') {
            updateSV(mouseX, mouseY);
            return true;
        }
        if (popupFeature != null && dragging == 'H') {
            updateHue(mouseY);
            return true;
        }
        if (popupFeature != null && dragging == 'L' && activeSlider != null) {
            activeSlider.setNorm((mouseX - activeSlider.x) / activeSlider.w);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = ' ';
        activeSlider = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && popupFeature != null) {
            closePopup();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        ModConfig.save();
        if (this.client != null && parent != null) {
            this.client.setScreen(parent);
        } else {
            super.close();
        }
    }

    private class Feature {
        final String name;
        final Supplier<Boolean> get;
        final Consumer<Boolean> set;
        final boolean hasPopup;

        Feature(String name, Supplier<Boolean> get, Consumer<Boolean> set, boolean hasPopup) {
            this.name = name;
            this.get = get;
            this.set = set;
            this.hasPopup = hasPopup;
        }

        boolean matches(String f) {
            return f.isEmpty() || name.toLowerCase().contains(f);
        }
    }

    private class Slider {
        final String label;
        final double min, max;
        final Supplier<Float> get;
        final Consumer<Float> set;
        float x, y, w, h;

        Slider(String label, double min, double max, Supplier<Float> get, Consumer<Float> set) {
            this.label = label;
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
        }

        float norm() {
            return clamp01((float) ((get.get() - min) / (max - min)));
        }

        void setNorm(double n) {
            if (n < 0) n = 0;
            if (n > 1) n = 1;
            float v = (float) (min + n * (max - min));
            set.accept(Math.round(v * 100f) / 100f);
        }

        String display() {
            float v = get.get();
            return String.format("%.2f", v);
        }
    }
}
