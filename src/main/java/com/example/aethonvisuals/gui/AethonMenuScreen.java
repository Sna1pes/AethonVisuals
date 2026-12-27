package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class AethonMenuScreen extends Screen {

    private static final int BG = 0xC0101014;
    private static final int PANEL = 0xF016161C;
    private static final int PANEL_BORDER = 0xFF3A3A46;
    private static final int ROW_HOVER = 0xFF22222A;
    private static final int ACCENT = 0xFF55FFFF;
    private static final int FG = 0xFFE8E8F0;
    private static final int FG_DIM = 0xFF9A9AA8;
    private static final int TRACK = 0xFF26262E;
    private static final int TRACK_FILL = 0xFF2E7F7F;

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 240;
    private static final int HEADER_H = 26;
    private static final int SEARCH_H = 16;
    private static final int COL_GAP = 6;
    private static final int ROW_H = 15;

    private final List<Column> columns = new ArrayList<>();
    private TextFieldWidget searchBox;

    private final Slider sizeSlider = new Slider(0.5f, 3.0f, v -> ModConfig.get().arrowsSize = v);
    private final Slider radiusSlider = new Slider(0.4f, 1.5f, v -> ModConfig.get().arrowsRadius = v);
    private Slider activeSlider = null;

    private boolean arrowsPopupOpen = false;
    private boolean paletteOpen = false;
    private int paletteTarget = 0; // 0 = стрелки, 1 = China Hat

    private float hue = 0.0f, sat = 1.0f, val = 1.0f;
    private boolean draggingSV = false;
    private boolean draggingHue = false;

    // геометрия, пересчитывается каждый кадр в render
    private int panelX, panelY, panelW;
    private int searchX, searchY, searchW;
    private int popupX, popupY, popupW, popupH;
    private int svX, svY, svW, svH;
    private int hueX, hueY, hueW, hueH;
    private int swatchX, swatchY;

    public AethonMenuScreen() {
        super(Text.literal("Aethon"));
    }

    public AethonMenuScreen(Screen parent) {
        this();
    }

    @Override
    protected void init() {
        columns.clear();
        ModConfig c = ModConfig.get();

        Column combat = new Column("Combat");
        combat.add(new Feature("Player Arrows", () -> c.arrowsEnabled, v -> c.arrowsEnabled = v));
        columns.add(combat);

        Column movement = new Column("Movement");
        movement.add(new Feature("No Delay", () -> c.noDelayEnabled, v -> c.noDelayEnabled = v));
        columns.add(movement);

        Column render = new Column("Render");
        render.add(new Feature("China Hat", () -> c.chinaHatEnabled, v -> c.chinaHatEnabled = v));
        render.add(new Feature("Entity Box", () -> c.entityBoxEnabled, v -> c.entityBoxEnabled = v));
        render.add(new Feature("Full Bright", () -> c.fullBrightEnabled, v -> c.fullBrightEnabled = v));
        render.add(new Feature("Item Physic", () -> c.itemPhysicsEnabled, v -> c.itemPhysicsEnabled = v));
        columns.add(render);

        Column misc = new Column("Misc");
        misc.add(new Feature("Interface", () -> c.interfaceEnabled, v -> c.interfaceEnabled = v));
        columns.add(misc);

        panelW = Math.min(PANEL_W, this.width - 12);
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - PANEL_H) / 2;

        searchX = panelX + 8;
        searchY = panelY + PANEL_H - SEARCH_H - 8;
        searchW = panelW - 16;

        searchBox = new TextFieldWidget(this.textRenderer, searchX, searchY, searchW, SEARCH_H, Text.literal("Поиск"));
        searchBox.setText("");
        addDrawableChild(searchBox);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, 4, 0xFFFF2020);
        context.drawText(this.textRenderer, "AETHON", 8, 8, 0xFFFFFF40, true);
        ModConfig c = ModConfig.get();
        String query = searchBox.getText().trim().toLowerCase();

        context.fill(0, 0, this.width, this.height, BG);
        context.fill(panelX, panelY, panelX + panelW, panelY + PANEL_H, PANEL);
        drawBorder(context, panelX, panelY, panelW, PANEL_H, PANEL_BORDER);
        context.drawText(this.textRenderer, "Aethon", panelX + 8, panelY + 8, ACCENT, false);

        List<Column> visible = new ArrayList<>();
        for (Column col : columns) {
            if (col.matches(query)) visible.add(col);
        }
        if (!visible.isEmpty()) {
            int n = visible.size();
            int cw = Math.max(40, (panelW - 16 - COL_GAP * (n - 1)) / n);
            int cx = panelX + 8;
            int y0 = panelY + HEADER_H;
            for (Column col : visible) {
                context.drawText(this.textRenderer, col.name, cx, y0, ACCENT, false);
                int ry = y0 + 13;
                for (Feature f : col.features) {
                    f.rx = cx;
                    f.ry = ry;
                    f.rw = cw;
                    f.rh = ROW_H;
                    f.visible = query.isEmpty() || f.name.toLowerCase().contains(query);
                    if (f.visible) {
                        boolean hover = inBox(mouseX, mouseY, f.rx, f.ry, f.rw, f.rh);
                        if (hover) context.fill(f.rx, f.ry, f.rx + f.rw, f.ry + f.rh, ROW_HOVER);
                        boolean on = f.on();
                        context.fill(f.rx + 1, f.ry + 4, f.rx + 8, f.ry + 11, on ? ACCENT : TRACK);
                        drawBorder(context, f.rx, f.ry + 3, 8, 8, PANEL_BORDER);
                        context.drawText(this.textRenderer, f.name, f.rx + 12, f.ry + 4, on ? FG : FG_DIM, false);
                    }
                    ry += ROW_H;
                }
                cx += cw + COL_GAP;
            }
        }

        searchBox.render(context, mouseX, mouseY, delta);
        drawBorder(context, searchX, searchY, searchW, SEARCH_H, searchBox.isFocused() ? ACCENT : PANEL_BORDER);

        if (arrowsPopupOpen) {
            popupW = 170;
            popupH = 150;
            popupX = panelX + (panelW - popupW) / 2;
            popupY = panelY + (PANEL_H - popupH) / 2;
            context.fill(popupX, popupY, popupX + popupW, popupY + popupH, PANEL);
            drawBorder(context, popupX, popupY, popupW, popupH, ACCENT);
            context.drawText(this.textRenderer, "Player Arrows", popupX + 10, popupY + 6, ACCENT, false);

            drawSlider(context, sizeSlider, popupX + 10, popupY + 22, popupW - 20);
            drawSlider(context, radiusSlider, popupX + 10, popupY + 46, popupW - 20);

            svX = popupX + 10;
            svY = popupY + 70;
            svW = popupW - 20;
            svH = 44;
            hueX = popupX + 10;
            hueY = popupY + 118;
            hueW = popupW - 20;
            hueH = 8;
            swatchX = popupX + 10;
            swatchY = popupY + 130;
            drawPalette(context, 0xFF000000 | c.arrowsColor);
        }

        if (paletteOpen) {
            popupW = 130;
            popupH = 128;
            popupX = panelX + (panelW - popupW) / 2;
            popupY = panelY + (PANEL_H - popupH) / 2;
            context.fill(popupX, popupY, popupX + popupW, popupY + popupH, PANEL);
            drawBorder(context, popupX, popupY, popupW, popupH, ACCENT);
            context.drawText(this.textRenderer, paletteTarget == 0 ? "Цвет стрелок" : "Цвет China Hat", popupX + 10, popupY + 6, ACCENT, false);

            svX = popupX + 10;
            svY = popupY + 20;
            svW = popupW - 20;
            svH = 70;
            hueX = popupX + 10;
            hueY = popupY + 96;
            hueW = popupW - 20;
            hueH = 8;
            swatchX = popupX + 10;
            swatchY = popupY + 108;
            drawPalette(context, 0xFF000000 | hsvToRgb(hue, sat, val));
        }
    }

    private void drawSlider(DrawContext context, Slider s, int x, int y, int w) {
        s.x = x;
        s.y = y + 9;
        s.w = w;
        context.drawText(this.textRenderer, s.label(), x, y, FG_DIM, false);
        context.fill(x, y + 9, x + w, y + 15, TRACK);
        int fx = x + (int) (w * s.norm);
        if (fx > x) context.fill(x, y + 9, fx, y + 15, TRACK_FILL);
        context.fill(fx - 1, y + 8, fx + 1, y + 16, FG);
        drawBorder(context, x, y + 9, w, 6, PANEL_BORDER);
    }

    private void drawPalette(DrawContext context, int currentColor) {
        int step = 2;
        for (int i = 0; i < svW; i += step) {
            float sx = Math.min(1.0f, (i + 1.0f) / svW);
            context.fill(svX + i, svY, Math.min(svX + i + step, svX + svW), svY + svH, 0xFF000000 | hsvToRgb(hue, sx, 1.0f));
        }
        for (int j = 0; j < svH; j += step) {
            int a = (int) (255.0f * Math.min(1.0f, (j + 1.0f) / svH));
            context.fill(svX, svY + j, svX + svW, Math.min(svY + j + step, svY + svH), (a << 24) & 0xFF000000);
        }
        for (int i = 0; i < hueW; i += step) {
            float h = Math.min(1.0f, (i + 1.0f) / hueW);
            context.fill(hueX + i, hueY, Math.min(hueX + i + step, hueX + hueW), hueY + hueH, 0xFF000000 | hsvToRgb(h, 1.0f, 1.0f));
        }
        int mx = svX + (int) (sat * svW);
        int my = svY + (int) ((1.0f - val) * svH);
        drawBorder(context, mx - 2, my - 2, 5, 5, 0xFFFFFFFF);
        drawBorder(context, svX, svY, svW, svH, PANEL_BORDER);
        int hx = hueX + (int) (hue * hueW);
        context.fill(hx - 1, hueY, hx + 1, hueY + hueH, 0xFFFFFFFF);
        drawBorder(context, hueX, hueY, hueW, hueH, PANEL_BORDER);
        context.fill(swatchX, swatchY, swatchX + 12, swatchY + 12, currentColor);
        drawBorder(context, swatchX, swatchY, 12, 12, PANEL_BORDER);
    }

    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();
        if (button != 0 && button != 1) return true;

        if (paletteOpen) {
            if (inBox(mx, my, svX, svY, svW, svH)) {
                draggingSV = true;
                updateSV(mx, my);
                return true;
            }
            if (inBox(mx, my, hueX, hueY, hueW, hueH)) {
                draggingHue = true;
                updateHue(mx);
                return true;
            }
            if (!inBox(mx, my, popupX, popupY, popupW, popupH)) {
                paletteOpen = false;
            }
            return true;
        }

        if (arrowsPopupOpen) {
            if (inBox(mx, my, sizeSlider.x, sizeSlider.y, sizeSlider.w, 8)) {
                activeSlider = sizeSlider;
                sizeSlider.setNorm(clampF((float) ((mx - sizeSlider.x) / sizeSlider.w)));
                return true;
            }
            if (inBox(mx, my, radiusSlider.x, radiusSlider.y, radiusSlider.w, 8)) {
                activeSlider = radiusSlider;
                radiusSlider.setNorm(clampF((float) ((mx - radiusSlider.x) / radiusSlider.w)));
                return true;
            }
            if (inBox(mx, my, swatchX, swatchY, 12, 12)) {
                paletteTarget = 0;
                openPaletteState(ModConfig.get().arrowsColor);
                return true;
            }
            if (!inBox(mx, my, popupX, popupY, popupW, popupH)) {
                arrowsPopupOpen = false;
            }
            return true;
        }

        if (inBox(mx, my, searchX, searchY, searchW, SEARCH_H)) {
            searchBox.setFocused(true);
            this.setFocused(searchBox);
            return true;
        }
        if (searchBox.isFocused()) {
            searchBox.setFocused(false);
            this.setFocused(null);
            return true;
        }

        if (inBox(mx, my, panelX, panelY, panelW, HEADER_H)) {
            return true;
        }

        for (Column col : columns) {
            for (Feature f : col.features) {
                if (f.visible && inBox(mx, my, f.rx, f.ry, f.rw, f.rh)) {
                    if (button == 1) {
                        if (f.name.equals("Player Arrows")) {
                            paletteTarget = 0;
                            openArrowsPopupState();
                            return true;
                        }
                        if (f.name.equals("China Hat")) {
                            paletteTarget = 1;
                            openPaletteState(ModConfig.get().chinaHatColor);
                            return true;
                        }
                    } else {
                        f.toggle();
                        ModConfig.save();
                    }
                    return true;
                }
            }
        }
        return true;
    }

    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        double mx = click.x();
        double my = click.y();
        if (activeSlider != null) {
            activeSlider.setNorm(clampF((float) ((mx - activeSlider.x) / activeSlider.w)));
            return true;
        }
        if (draggingSV) {
            updateSV(mx, my);
            return true;
        }
        if (draggingHue) {
            updateHue(mx);
            return true;
        }
        return true;
    }

    public boolean mouseReleased(Click click) {
        activeSlider = null;
        draggingSV = false;
        draggingHue = false;
        ModConfig.save();
        return true;
    }

    private void openArrowsPopupState() {
        ModConfig c = ModConfig.get();
        sizeSlider.norm = clampF((c.arrowsSize - sizeSlider.min) / (sizeSlider.max - sizeSlider.min));
        radiusSlider.norm = clampF((c.arrowsRadius - radiusSlider.min) / (radiusSlider.max - radiusSlider.min));
        arrowsPopupOpen = true;
    }

    private void openPaletteState(int color) {
        float[] hsv = rgbToHsv((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        paletteOpen = true;
    }

    private void updateSV(double mx, double my) {
        sat = clampF((float) ((mx - svX) / svW));
        val = 1.0f - clampF((float) ((my - svY) / svH));
        applyColor();
    }

    private void updateHue(double mx) {
        hue = clampF((float) ((mx - hueX) / hueW));
        applyColor();
    }

    private void applyColor() {
        int rgb = 0xFF000000 | hsvToRgb(hue, sat, val);
        ModConfig c = ModConfig.get();
        if (paletteTarget == 0) c.arrowsColor = rgb;
        else c.chinaHatColor = rgb;
    }

    private static boolean inBox(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static float clampF(float v) {
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }

    private static int hsvToRgb(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        int i = (int) (h * 6.0f);
        float f = h * 6.0f - i;
        float p = v * (1.0f - s);
        float q = v * (1.0f - f * s);
        float t = v * (1.0f - (1.0f - f) * s);
        float r;
        float g;
        float b;
        switch (i % 6) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return ((int) (r * 255.0f) << 16) | ((int) (g * 255.0f) << 8) | (int) (b * 255.0f);
    }

    private static float[] rgbToHsv(float r0, float g0, float b0) {
        float r = r0 / 255.0f;
        float g = g0 / 255.0f;
        float b = b0 / 255.0f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h = 0.0f;
        if (d > 0.00001f) {
            if (max == r) h = ((g - b) / d) % 6.0f;
            else if (max == g) h = (b - r) / d + 2.0f;
            else h = (r - g) / d + 4.0f;
            h = h / 6.0f;
            if (h < 0.0f) h += 1.0f;
        }
        float s = max <= 0.00001f ? 0.0f : d / max;
        return new float[] {h, s, max};
    }

    private static class Column {
        final String name;
        final List<Feature> features = new ArrayList<>();

        Column(String name) {
            this.name = name;
        }

        void add(Feature f) {
            features.add(f);
        }

        boolean matches(String query) {
            if (query.isEmpty()) return true;
            if (name.toLowerCase().contains(query)) return true;
            for (Feature f : features) {
                if (f.name.toLowerCase().contains(query)) return true;
            }
            return false;
        }
    }

    private static class Feature {
        final String name;
        final BooleanSupplier getter;
        final Consumer<Boolean> setter;
        int rx, ry, rw, rh;
        boolean visible = true;

        Feature(String name, BooleanSupplier getter, Consumer<Boolean> setter) {
            this.name = name;
            this.getter = getter;
            this.setter = setter;
        }

        boolean on() {
            return getter.getAsBoolean();
        }

        void toggle() {
            setter.accept(!on());
        }
    }

    private static class Slider {
        final float min;
        final float max;
        final Consumer<Float> setter;
        float norm = 1.0f;
        float x, y, w;

        Slider(float min, float max, Consumer<Float> setter) {
            this.min = min;
            this.max = max;
            this.setter = setter;
        }

        float value() {
            return min + (max - min) * norm;
        }

        void setNorm(float n) {
            norm = n < 0.0f ? 0.0f : (n > 1.0f ? 1.0f : n);
            setter.accept(value());
        }

        String label() {
            return String.format("%.2f", value());
        }
    }
}
