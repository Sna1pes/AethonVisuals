package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

public class AethonMenuScreen extends Screen {

    private static final int PANEL_W = 328;
    private static final int PANEL_H = 190;
    private static final int HEADER_H = 18;
    private static final int SEARCH_H = 16;
    private static final int ROW_H = 15;

    private static final int BG = 0xE0101014;
    private static final int BG_LIGHT = 0xFF26262E;
    private static final int FG = 0xFFE8E8EE;
    private static final int FG_DIM = 0xFF9A9AA6;
    private static final int ACCENT = 0xFF55FFFF;

    private final Screen parent;
    private final List<List<Feature>> columns = new ArrayList<>();
    private static final List<String> COLUMN_NAMES = List.of("Combat", "Movement", "Render", "Player", "Misc");

    private String query = "";
    private boolean searchFocused = false;

    private TextFieldWidget searchBox;

    private Feature openFeature;
    private boolean paletteOpen;
    private String paletteTarget = "";
    private float hue, sat, val;

    private Slider sizeSlider, radiusSlider, activeSlider;
    private boolean draggingSv, draggingHue;

    private static class Feature {
        final String name;
        final Supplier<Boolean> get;
        final Consumer<Boolean> set;
        final boolean popup;

        Feature(String name, Supplier<Boolean> get, Consumer<Boolean> set, boolean popup) {
            this.name = name;
            this.get = get;
            this.set = set;
            this.popup = popup;
        }
    }

    private static class Slider {
        final String name;
        final DoubleSupplier get;
        final DoubleConsumer set;
        final double min, max;
        float x, y, w;

        Slider(String name, DoubleSupplier get, DoubleConsumer set, double min, double max) {
            this.name = name;
            this.get = get;
            this.set = set;
            this.min = min;
            this.max = max;
            this.x = 0;
            this.y = 0;
            this.w = 0;
        }

        double norm() {
            return MathHelper.clamp((get.getAsDouble() - min) / (max - min), 0.0, 1.0);
        }

        void setNorm(double n) {
            set.accept(min + MathHelper.clamp(n, 0.0, 1.0) * (max - min));
        }
    }

    public AethonMenuScreen() {
        this(null);
    }

    public AethonMenuScreen(Screen parent) {
        super(Text.literal("Aethon Menu"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        buildColumns();

        int sx = panelX() + 8;
        int sy = searchY();
        searchBox = new TextFieldWidget(this.textRenderer, sx, sy, PANEL_W - 16, SEARCH_H, Text.literal("Search"));
        searchBox.setMaxLength(20);
        searchBox.setText("");
        searchBox.setChangedListener(s -> query = s);
        searchFocused = false;
    }

    private void buildColumns() {
        ModConfig c = ModConfig.get();
        columns.clear();

        List<Feature> combat = new ArrayList<>();
        List<Feature> movement = new ArrayList<>();
        List<Feature> render = new ArrayList<>();
        List<Feature> player = new ArrayList<>();
        List<Feature> misc = new ArrayList<>();

        movement.add(new Feature("No Delay", () -> c.noDelayEnabled, v -> c.noDelayEnabled = v, false));

        render.add(new Feature("China Hat", () -> c.chinaHatEnabled, v -> c.chinaHatEnabled = v, true));
        render.add(new Feature("Entity Box", () -> c.entityBoxEnabled, v -> c.entityBoxEnabled = v, false));
        render.add(new Feature("Full Bright", () -> c.fullBrightEnabled, v -> c.fullBrightEnabled = v, false));
        render.add(new Feature("Item Physic", () -> c.itemPhysicsEnabled, v -> c.itemPhysicsEnabled = v, false));
        render.add(new Feature("Interface", () -> c.interfaceEnabled, v -> c.interfaceEnabled = v, false));

        player.add(new Feature("Player Arrows", () -> c.arrowsEnabled, v -> c.arrowsEnabled = v, true));

        columns.add(combat);
        columns.add(movement);
        columns.add(render);
        columns.add(player);
        columns.add(misc);

        sizeSlider = new Slider("Size", () -> c.arrowsSize, v -> c.arrowsSize = (float) v, 0.5, 3.0);
        radiusSlider = new Slider("Radius", () -> c.arrowsRadius, v -> c.arrowsRadius = (float) v, 0.4, 1.5);
        activeSlider = null;
        openFeature = null;
        paletteOpen = false;
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return (this.height - PANEL_H) / 2;
    }

    private int colW() {
        return 62;
    }

    private int colsX() {
        return panelX() + 8;
    }

    private int colsY() {
        return panelY() + HEADER_H + 6;
    }

    private int searchY() {
        return panelY() + PANEL_H - SEARCH_H - 6;
    }

    private List<Feature> visibleFeatures(int columnIndex) {
        List<Feature> result = new ArrayList<>();
        String q = query.toLowerCase();
        for (Feature f : columns.get(columnIndex)) {
            if (q.isEmpty() || f.name.toLowerCase().contains(q)) {
                result.add(f);
            }
        }
        return result;
    }

    private static void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y + 1, x + 1, y + h - 1, color);
        context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x0 = panelX();
        int y0 = panelY();

        context.fill(0, 0, this.width, this.height, 0x88000000);
        context.fill(x0, y0, x0 + PANEL_W, y0 + PANEL_H, BG);
        drawBorder(context, x0, y0, PANEL_W, PANEL_H, 0xFF3A3A46);

        String title = "Aethon Visuals";
        int titleX = x0 + (PANEL_W - this.textRenderer.getWidth(title)) / 2;
        context.drawText(this.textRenderer, title, titleX, y0 + 5, FG, false);

        for (int ci = 0; ci < columns.size(); ci++) {
            int cx = colsX() + ci * (colW() + 2);
            context.drawText(this.textRenderer, COLUMN_NAMES.get(ci), cx, colsY(), FG_DIM, false);
            int y = colsY() + 13;
            for (Feature f : visibleFeatures(ci)) {
                boolean on = f.get.get();
                context.fill(cx, y, cx + 7, y + 7, on ? ACCENT : BG_LIGHT);
                drawBorder(context, cx, y, 7, 7, on ? ACCENT : FG_DIM);
                String label = f.popup ? f.name + " ..." : f.name;
                context.drawText(this.textRenderer, label, cx + 11, y, on ? FG : FG_DIM, false);
                y += ROW_H;
            }
        }

        if (query.isEmpty() && !searchFocused) {
            context.drawText(this.textRenderer, "Поиск по модулям", x0 + 13, searchY() + 4, FG_DIM, false);
        }

        if (openFeature != null) {
            renderPopup(context, mouseX, mouseY);
        }

        searchBox.render(context, mouseX, mouseY, delta);
    }

    private int popupW() {
        return 132;
    }

    private int popupH() {
        if (paletteOpen) return 144;
        if (openFeature != null && openFeature.name.equals("Player Arrows")) return 118;
        return 66;
    }

    private int popupX() {
        int px = panelX() + PANEL_W + 6;
        if (px + popupW() > this.width) px = panelX() - popupW() - 6;
        return px;
    }

    private int popupY() {
        return panelY();
    }

    private int sliderW() {
        return popupW() - 20;
    }

    private void renderPopup(DrawContext context, int mouseX, int mouseY) {
        int px = popupX();
        int py = popupY();
        int pw = popupW();
        int ph = popupH();

        context.fill(px, py, px + pw, py + ph, BG);
        drawBorder(context, px, py, pw, ph, ACCENT);

        context.drawText(this.textRenderer, openFeature.name, px + 8, py + 5, FG, false);

        if (paletteOpen) {
            renderPalette(context, px, py);
            return;
        }

        if (openFeature.name.equals("Player Arrows")) {
            drawSlider(context, sizeSlider, px + 10, py + 24);
            drawSlider(context, radiusSlider, px + 10, py + 48);
            drawSwatch(context, px + 10, py + 74, ModConfig.get().arrowsColor);
            context.drawText(this.textRenderer, "Цвет", px + 34, py + 79, FG_DIM, false);
        } else {
            drawSwatch(context, px + 10, py + 26, ModConfig.get().chinaHatColor);
            context.drawText(this.textRenderer, "Цвет", px + 34, py + 31, FG_DIM, false);
        }
    }

    private void drawSlider(DrawContext context, Slider slider, int x, int y) {
        int w = sliderW();
        double n = slider.norm();
        context.drawText(this.textRenderer, slider.name, x, y - 10, FG_DIM, false);
        context.fill(x, y, x + w, y + 4, BG_LIGHT);
        int hx = x + (int) (w * n);
        context.fill(x, y, hx, y + 4, ACCENT);
        context.fill(hx - 2, y - 2, hx + 2, y + 6, FG);
        slider.x = x;
        slider.y = y;
        slider.w = w;
    }

    private void drawSwatch(DrawContext context, int x, int y, int color) {
        context.fill(x, y, x + 18, y + 18, color);
        drawBorder(context, x, y, 18, 18, 0xFF3A3A46);
    }

    private void renderPalette(DrawContext context, int px, int py) {
        int sx = px + 10;
        int sy = py + 20;
        int sw = popupW() - 20;
        int sh = 80;
        int target = hsvToRgb(hue, sat, val);
        for (int i = 0; i < sw; i++) {
            for (int j = 0; j < sh; j += 2) {
                float s = i / (float) sw;
                float v = 1.0f - j / (float) sh;
                context.fill(sx + i, sy + j, sx + i + 1, sy + j + 2, hsvToRgb(hue, s, v));
            }
        }
        int cx = sx + (int) (sat * sw) - 2;
        int cy = sy + (int) ((1.0f - val) * sh) - 2;
        drawBorder(context, cx, cy, 4, 4, 0xFFFFFFFF);

        int hy = sy + sh + 6;
        for (int i = 0; i < sw; i++) {
            context.fill(sx + i, hy, sx + i + 1, hy + 8, hsvToRgb(i / (float) sw, 1.0f, 1.0f));
        }
        int hx = sx + (int) (hue / 360.0f * sw) - 1;
        drawBorder(context, hx - 1, hy, 3, 8, 0xFFFFFFFF);

        drawSwatch(context, sx, hy + 14, 0xFF000000 | target);
    }

    private void applyColor(int rgb) {
        ModConfig c = ModConfig.get();
        if (paletteTarget.equals("arrows")) {
            c.arrowsColor = rgb;
        } else {
            c.chinaHatColor = rgb;
        }
    }

    private void syncHsvFromColor() {
        int rgb = paletteTarget.equals("arrows") ? ModConfig.get().arrowsColor : ModConfig.get().chinaHatColor;
        float[] hsv = rgbToHsv(rgb);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
    }

    private static float[] rgbToHsv(int rgb) {
        float r = (rgb >> 16 & 0xFF) / 255.0f;
        float g = (rgb >> 8 & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h = 0;
        if (d > 0) {
            if (max == r) h = ((g - b) / d) % 6;
            else if (max == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h *= 60;
            if (h < 0) h += 360;
        }
        float s = max == 0 ? 0 : d / max;
        return new float[]{h, s, max};
    }

    private static int hsvToRgb(float h, float s, float v) {
        h = (h % 360 + 360) % 360;
        int i = (int) (h / 60) % 6;
        float f = h / 60 - i;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        float r = 0, g = 0, b = 0;
        switch (i) {
            case 0: r = v; g = t; break;
            case 1: r = q; g = v; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            case 5: r = v; g = p; b = q; break;
        }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    private int[] hitFeature(double mx, double my) {
        int top = colsY() + 13;
        for (int ci = 0; ci < columns.size(); ci++) {
            int cx = colsX() + ci * (colW() + 2);
            int y = top;
            for (Feature f : visibleFeatures(ci)) {
                if (mx >= cx && mx <= cx + colW() && my >= y && my < y + ROW_H) {
                    return new int[]{ci, columns.get(ci).indexOf(f)};
                }
                y += ROW_H;
            }
        }
        return null;
    }

    private boolean popupHandlesClick(double mx, double my) {
        int px = popupX();
        int py = popupY();
        int pw = popupW();
        int ph = popupH();

        if (paletteOpen) {
            int sx = px + 10;
            int sy = py + 20;
            int sw = popupW() - 20;
            if (mx >= sx && mx <= sx + sw && my >= sy && my <= sy + 80) {
                draggingSv = true;
                sat = MathHelper.clamp((float) ((mx - sx) / sw), 0, 1);
                val = 1.0f - MathHelper.clamp((float) ((my - sy) / 80), 0, 1);
                applyColor(0xFF000000 | hsvToRgb(hue, sat, val));
                return true;
            }
            int hy = sy + 86;
            if (mx >= sx && mx <= sx + sw && my >= hy && my <= hy + 8) {
                draggingHue = true;
                hue = (float) ((mx - sx) / sw) * 360.0f;
                applyColor(0xFF000000 | hsvToRgb(hue, sat, val));
                return true;
            }
            return mx >= px && mx <= px + pw && my >= py && my <= py + ph;
        }

        if (openFeature.name.equals("Player Arrows")) {
            if (trySliderClick(sizeSlider, mx, my, px, py + 24)) return true;
            if (trySliderClick(radiusSlider, mx, my, px, py + 48)) return true;
            if (mx >= px + 10 && mx <= px + 28 && my >= py + 74 && my <= py + 92) {
                paletteTarget = "arrows";
                syncHsvFromColor();
                paletteOpen = true;
                return true;
            }
        } else {
            if (mx >= px + 10 && mx <= px + 28 && my >= py + 26 && my <= py + 44) {
                paletteTarget = "china";
                syncHsvFromColor();
                paletteOpen = true;
                return true;
            }
        }
        return mx >= px && mx <= px + pw && my >= py && my <= py + ph;
    }

    private boolean trySliderClick(Slider slider, double mx, double my, int px, int y) {
        int x = px + 10;
        int w = sliderW();
        if (mx >= x - 4 && mx <= x + w + 4 && my >= y - 4 && my <= y + 8) {
            activeSlider = slider;
            slider.setNorm((mx - x) / w);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();
        int x0 = panelX();
        int y0 = panelY();

        if (openFeature != null && popupHandlesClick(mx, my)) {
            return true;
        }

        int sx = x0 + 8;
        int sy = searchY();
        if (mx >= sx && mx <= sx + PANEL_W - 16 && my >= sy && my <= sy + SEARCH_H) {
            searchFocused = true;
            this.setFocused(searchBox);
            return true;
        }

        this.setFocused(null);
        searchFocused = false;

        int[] hit = hitFeature(mx, my);
        if (hit != null) {
            Feature f = columns.get(hit[0]).get(hit[1]);
            f.set.accept(!f.get.get());
            if (f.popup && button == 1) {
                openFeature = f;
                paletteOpen = false;
            }
            return true;
        }

        if (mx >= x0 && mx <= x0 + PANEL_W && my >= y0 && my <= y0 + PANEL_H) {
            if (openFeature != null) {
                openFeature = null;
                paletteOpen = false;
                return true;
            }
            return true;
        }

        if (openFeature != null) {
            openFeature = null;
            paletteOpen = false;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        double mx = click.x();
        double my = click.y();

        if (paletteOpen && (draggingSv || draggingHue)) {
            int sx = popupX() + 10;
            int sy = popupY() + 20;
            int sw = popupW() - 20;
            if (draggingSv) {
                sat = MathHelper.clamp((float) ((mx - sx) / sw), 0, 1);
                val = 1.0f - MathHelper.clamp((float) ((my - sy) / 80), 0, 1);
                applyColor(0xFF000000 | hsvToRgb(hue, sat, val));
                return true;
            }
            if (draggingHue) {
                hue = MathHelper.clamp((float) ((mx - sx) / sw), 0, 1) * 360.0f;
                applyColor(0xFF000000 | hsvToRgb(hue, sat, val));
                return true;
            }
        }
        if (activeSlider != null) {
            activeSlider.setNorm((mx - activeSlider.x) / activeSlider.w);
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        draggingSv = false;
        draggingHue = false;
        activeSlider = null;
        return super.mouseReleased(click);
    }

    private void closeMenu() {
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
