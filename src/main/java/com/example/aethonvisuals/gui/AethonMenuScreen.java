package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

public class AethonMenuScreen extends Screen {

    // палитра интерфейса
    private static final int COL_BACKDROP = 0xCC0B0B12;
    private static final int COL_PANEL   = 0xF0161620;
    private static final int COL_ROW     = 0xFF1E1E2A;
    private static final int COL_HOVER   = 0xFF2A2A3A;
    private static final int COL_ACCENT  = 0xFF7C5CFF;
    private static final int COL_TEXT    = 0xFFE8E8F0;
    private static final int COL_DIM     = 0xFF8A8A98;
    private static final int COL_BORDER  = 0xFF3A3A46;

    private static final int PANEL_W = 220;
    private static final int ROW_H = 22;
    private static final int SEARCH_H = 24;
    private static final int COL_GAP = 8;
    private static final int MARGIN = 16;

    private final Screen parent;
    private final List<String> titles = new ArrayList<>();
    private final List<List<Feature>> columns = new ArrayList<>();

    private String search = "";
    private boolean searchFocused = false;

    private Feature openFeature = null;
    private int popupX, popupY, popupW, popupH;

    private float hue = 0f, sat = 1f, val = 1f;

    private Slider activeSlider = null;
    private boolean draggingSv = false;
    private boolean draggingHue = false;

    private int svX, svY, svW = 150, svH = 80;
    private int hueX, hueY, hueW = 150, hueH = 8;

    public AethonMenuScreen() {
        this(null);
    }

    public AethonMenuScreen(Screen parent) {
        super(Text.literal("Aethon Menu"));
        this.parent = parent;
    }

    protected void init() {
        rebuild();
    }

    private void rebuild() {
        ModConfig c = ModConfig.get();
        titles.clear();
        columns.clear();

        titles.add("Combat");
        columns.add(new ArrayList<>());

        titles.add("Movement");
        List<Feature> movement = new ArrayList<>();
        movement.add(new Feature("No Delay", () -> c.noDelayEnabled, v -> c.noDelayEnabled = v, false, null, null));
        columns.add(movement);

        titles.add("Render");
        List<Feature> render = new ArrayList<>();
        render.add(new Feature("China Hat", () -> c.chinaHatEnabled, v -> c.chinaHatEnabled = v, true,
                () -> c.chinaHatColor, v -> c.chinaHatColor = v));
        render.add(new Feature("Entity Box", () -> c.entityBoxEnabled, v -> c.entityBoxEnabled = v, false, null, null));
        render.add(new Feature("Full Bright", () -> c.fullBrightEnabled, v -> c.fullBrightEnabled = v, false, null, null));
        render.add(new Feature("Item Physic", () -> c.itemPhysicsEnabled, v -> c.itemPhysicsEnabled = v, false, null, null));
        render.add(new Feature("Interface", () -> c.interfaceEnabled, v -> c.interfaceEnabled = v, false, null, null));
        columns.add(render);

        titles.add("Player");
        List<Feature> player = new ArrayList<>();
        player.add(new Feature("Player Arrows", () -> c.arrowsEnabled, v -> c.arrowsEnabled = v, true,
                () -> c.arrowsColor, v -> c.arrowsColor = v));
        columns.add(player);

        titles.add("Misc");
        columns.add(new ArrayList<>());
    }

    private boolean visible(Feature f) {
        String q = search.trim().toLowerCase();
        return q.isEmpty() || f.name.toLowerCase().contains(q);
    }

    private List<Slider> slidersFor(Feature f) {
        List<Slider> list = new ArrayList<>();
        if (f == null) return list;
        if ("Player Arrows".equals(f.name)) {
            ModConfig c = ModConfig.get();
            list.add(new Slider("Size", () -> c.arrowsSize, v -> c.arrowsSize = (float) v, 0.5, 3.0));
            list.add(new Slider("Radius", () -> c.arrowsRadius, v -> c.arrowsRadius = (float) v, 0.4, 1.5));
        }
        return list;
    }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, COL_BACKDROP);

        int totalW = titles.size() * PANEL_W + (titles.size() - 1) * COL_GAP;
        int startX = (this.width - totalW) / 2;
        if (startX < MARGIN) startX = MARGIN;
        int startY = MARGIN;

        // шапка
        String header = "Aethon Menu";
        int hw = this.textRenderer.getWidth(header);
        context.drawText(this.textRenderer, header, (this.width - hw) / 2, 4, COL_TEXT, false);

        int maxRows = 0;
        for (List<Feature> col : columns) {
            int count = 0;
            for (Feature f : col) if (visible(f)) count++;
            if (count > maxRows) maxRows = count;
        }

        for (int ci = 0; ci < columns.size(); ci++) {
            int x = startX + ci * (PANEL_W + COL_GAP);
            int y = startY;

            context.fill(x, y, x + PANEL_W, y + 26, COL_PANEL);
            drawBorder(context, x, y, PANEL_W, 26, COL_BORDER);
            String title = titles.get(ci);
            int tw = this.textRenderer.getWidth(title);
            context.drawText(this.textRenderer, title, x + (PANEL_W - tw) / 2, y + 9, COL_TEXT, false);

            int ry = y + 26;
            for (Feature f : columns.get(ci)) {
                if (!visible(f)) continue;
                renderRow(context, f, x, ry, PANEL_W, mouseX, mouseY);
                ry += ROW_H;
            }
        }

        // поиск
        int searchY = startY + 26 + maxRows * ROW_H + 8;
        int sx = startX;
        int sw = totalW;
        boolean hov = inBox(mouseX, mouseY, sx, searchY, sw, SEARCH_H);
        context.fill(sx, searchY, sx + sw, searchY + SEARCH_H, searchFocused ? COL_HOVER : COL_PANEL);
        drawBorder(context, sx, searchY, sw, SEARCH_H, searchFocused ? COL_ACCENT : COL_BORDER);
        String cursor = searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "";
        String line;
        if (search.isEmpty()) {
            line = searchFocused ? cursor : "Поиск по модулям";
        } else {
            line = search + cursor;
        }
        int lineColor = search.isEmpty() && !searchFocused ? COL_DIM : COL_TEXT;
        context.drawText(this.textRenderer, line, sx + 8, searchY + (SEARCH_H - 8) / 2, lineColor, false);

        if (openFeature != null) renderPopup(context, mouseX, mouseY);
    }

    private void renderRow(DrawContext context, Feature f, int x, int y, int w, int mouseX, int mouseY) {
        boolean hover = inBox(mouseX, mouseY, x, y, w, ROW_H);
        boolean on = f.getter.getAsBoolean();
        context.fill(x, y, x + w, y + ROW_H, hover ? COL_HOVER : COL_ROW);
        drawBorder(context, x, y, w, ROW_H, COL_BORDER);

        // чекбокс
        int cbx = x + 6;
        int cby = y + (ROW_H - 12) / 2;
        context.fill(cbx, cby, cbx + 12, cby + 12, 0xFF0E0E16);
        if (on) context.fill(cbx + 2, cby + 2, cbx + 10, cby + 10, COL_ACCENT);
        drawBorder(context, cbx, cby, 12, 12, on ? COL_ACCENT : COL_BORDER);

        // название
        context.drawText(this.textRenderer, f.name, cbx + 18, y + (ROW_H - 8) / 2, on ? COL_TEXT : COL_DIM, false);

        // кнопка настроек
        if (f.hasSettings) {
            int dx = x + w - 16;
            for (int i = 0; i < 3; i++) {
                context.fill(dx + i * 4, y + ROW_H / 2 - 1, dx + i * 4 + 2, y + ROW_H / 2 + 1,
                        openFeature == f ? COL_ACCENT : COL_DIM);
            }
        }

        f.x = x;
        f.y = y;
        f.w = w;
        f.h = ROW_H;
    }

    private void renderPopup(DrawContext context, int mouseX, int mouseY) {
        List<Slider> sliders = slidersFor(openFeature);
        boolean hasPalette = openFeature.colorGetter != null;

        int w = 180;
        int h = 32 + sliders.size() * 24 + (hasPalette ? svH + 4 + hueH + 6 + 18 : 0);

        int x = openFeature.x + openFeature.w + 6;
        int y = openFeature.y;
        if (x + w > this.width - 4) x = this.width - w - 4;
        if (x < 4) x = 4;
        if (y + h > this.height - 4) y = this.height - h - 4;
        if (y < 4) y = 4;
        popupX = x;
        popupY = y;
        popupW = w;
        popupH = h;

        context.fill(x, y, x + w, y + h, COL_PANEL);
        drawBorder(context, x, y, w, h, COL_ACCENT);

        context.drawText(this.textRenderer, openFeature.name, x + 8, y + 8, COL_TEXT, false);

        int cy = y + 24;

        for (Slider s : sliders) {
            context.drawText(this.textRenderer, s.label, x + 8, cy, COL_DIM, false);
            int barY = cy + 10;
            context.fill(x + 8, barY, x + w - 8, barY + 8, COL_ROW);
            double n = s.norm();
            context.fill(x + 8, barY, x + 8 + (int) ((w - 16) * n), barY + 8, COL_ACCENT);
            drawBorder(context, x + 8, barY, w - 16, 8, COL_BORDER);
            s.x = x + 8;
            s.y = barY;
            s.w = w - 16;
            s.h = 8;
            cy += 24;
        }

        if (hasPalette) {
            svX = x + 8;
            svY = cy;
            svW = w - 16;
            svH = 80;
            drawSvSquare(context);
            cy += svH + 4;

            hueX = x + 8;
            hueY = cy;
            hueW = w - 16;
            hueH = 8;
            drawHueStrip(context);
            cy += hueH + 6;

            int rgb = openFeature.colorGetter.get() & 0xFFFFFF;
            context.fill(x + 8, cy, x + 40, cy + 10, 0xFF000000 | rgb);
            drawBorder(context, x + 8, cy, 32, 10, COL_BORDER);
            context.drawText(this.textRenderer, String.format("%06X", rgb), x + 48, cy + 1, COL_DIM, false);
        }
    }

    private void drawSvSquare(DrawContext context) {
        for (int i = 0; i < svW; i++) {
            float s = (float) i / svW;
            int col = hsvToRgb(hue, s, 1f);
            context.fillGradient(svX + i, svY, svX + i + 1, svY + svH, col, 0xFF000000);
        }
        int mx = svX + (int) (sat * svW);
        int my = svY + (int) ((1 - val) * svH);
        drawBorder(context, mx - 2, my - 2, 5, 5, 0xFFFFFFFF);
        drawBorder(context, svX, svY, svW, svH, COL_BORDER);
    }

    private void drawHueStrip(DrawContext context) {
        int bands = 30;
        for (int i = 0; i < bands; i++) {
            float hseg = (float) i / bands;
            int col = hsvToRgb(hseg, 1f, 1f);
            int x0 = hueX + (int) (hueW * hseg);
            int x1 = hueX + (int) (hueW * (i + 1.0f) / bands);
            if (x1 <= x0) x1 = x0 + 1;
            context.fill(x0, hueY, x1, hueY + hueH, col);
        }
        int hx = hueX + (int) (hue * hueW);
        drawBorder(context, hx - 1, hueY - 1, 3, hueH + 2, 0xFFFFFFFF);
        drawBorder(context, hueX, hueY, hueW, hueH, COL_BORDER);
    }

    private static void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static int hsvToRgb(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        if (s < 0) s = 0;
        if (s > 1) s = 1;
        if (v < 0) v = 0;
        if (v > 1) v = 1;
        int i = (int) (h * 6) % 6;
        float f = h * 6 - (int) (h * 6);
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        float r, g, b;
        switch (i) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        int ri = (int) (r * 255);
        int gi = (int) (g * 255);
        int bi = (int) (b * 255);
        return 0xFF000000 | (ri << 16) | (gi << 8) | bi;
    }

    private static void rgbToHsv(int rgb, float[] out) {
        float r = (rgb >> 16 & 0xFF) / 255f;
        float g = (rgb >> 8 & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h;
        if (d <= 0) {
            h = 0f;
        } else if (max == r) {
            h = ((g - b) / d) / 6f;
        } else if (max == g) {
            h = (2 + (b - r) / d) / 6f;
        } else {
            h = (4 + (r - g) / d) / 6f;
        }
        out[0] = h - (float) Math.floor(h);
        out[1] = max <= 0 ? 0 : d / max;
        out[2] = max;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // попап
        if (openFeature != null) {
            if (inBox(mouseX, mouseY, popupX, popupY, popupW, popupH)) {
                for (Slider s : slidersFor(openFeature)) {
                    if (inBox(mouseX, mouseY, s.x, s.y, s.w, s.h)) {
                        activeSlider = s;
                        s.setNorm((mouseX - s.x) / s.w);
                        return true;
                    }
                }
                if (openFeature.colorGetter != null) {
                    if (inBox(mouseX, mouseY, svX, svY, svW, svH)) {
                        draggingSv = true;
                        updateSv(mouseX, mouseY);
                        return true;
                    }
                    if (inBox(mouseX, mouseY, hueX, hueY, hueW, hueH + 4)) {
                        draggingHue = true;
                        updateHue(mouseX);
                        return true;
                    }
                }
                return true;
            }
            // клик мимо попапа — закрыть его
            openFeature = null;
            searchFocused = false;
            return true;
        }

        // строки функций
        for (List<Feature> col : columns) {
            for (Feature f : col) {
                if (!visible(f)) continue;
                if (inBox(mouseX, mouseY, f.x, f.y, f.w, f.h)) {
                    boolean onDots = f.hasSettings && inBox(mouseX, mouseY, f.x + f.w - 20, f.y, 20, f.h);
                    if (button == 1 || onDots) {
                        openFeature = f;
                        float[] hsv = new float[3];
                        if (f.colorGetter != null) {
                            rgbToHsv(f.colorGetter.get(), hsv);
                            hue = hsv[0];
                            sat = hsv[1];
                            val = hsv[2];
                        }
                    } else if (button == 0) {
                        f.setter.set(!f.getter.getAsBoolean());
                    }
                    return true;
                }
            }
        }

        // поиск
        int totalW = titles.size() * PANEL_W + (titles.size() - 1) * COL_GAP;
        int startX = (this.width - totalW) / 2;
        if (startX < MARGIN) startX = MARGIN;
        int startY = MARGIN;
        int maxRows = 0;
        for (List<Feature> col : columns) {
            int count = 0;
            for (Feature f : col) if (visible(f)) count++;
            if (count > maxRows) maxRows = count;
        }
        int searchY = startY + 26 + maxRows * ROW_H + 8;
        if (inBox(mouseX, mouseY, startX, searchY, totalW, SEARCH_H)) {
            searchFocused = true;
            return true;
        }
        searchFocused = false;
        return true;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        activeSlider = null;
        draggingSv = false;
        draggingHue = false;
        return true;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (activeSlider != null) {
            activeSlider.setNorm((mouseX - activeSlider.x) / activeSlider.w);
            return true;
        }
        if (draggingSv) {
            updateSv(mouseX, mouseY);
            return true;
        }
        if (draggingHue) {
            updateHue(mouseX);
            return true;
        }
        return false;
    }

    private void updateSv(double mx, double my) {
        float s = (float) ((mx - svX) / svW);
        float v = 1f - (float) ((my - svY) / svH);
        if (s < 0) s = 0;
        if (s > 1) s = 1;
        if (v < 0) v = 0;
        if (v > 1) v = 1;
        sat = s;
        val = v;
        applyColor();
    }

    private void updateHue(double mx) {
        float h = (float) ((mx - hueX) / hueW);
        if (h < 0) h = 0;
        if (h > 1) h = 1;
        hue = h;
        applyColor();
    }

    private void applyColor() {
        if (openFeature != null && openFeature.colorSetter != null) {
            openFeature.colorSetter.set(hsvToRgb(hue, sat, val));
        }
        ModConfig.save();
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // ESC
            if (openFeature != null) {
                openFeature = null;
            } else if (searchFocused) {
                searchFocused = false;
            } else {
                if (this.client != null) this.client.setScreen(null);
            }
            return true;
        }
        if (searchFocused) {
            if (keyCode == 259) { // BACKSPACE
                if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
                return true;
            }
            if (keyCode == 257) { // ENTER
                searchFocused = false;
                return true;
            }
            return true;
        }
        return false;
    }

    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && chr >= 32 && chr != 127) {
            search = search + chr;
            return true;
        }
        return false;
    }

    public boolean shouldPause() {
        return false;
    }

    private static final class Feature {
        final String name;
        final BooleanSupplier getter;
        final BoolSetter setter;
        final boolean hasSettings;
        final ColorGetter colorGetter;
        final ColorSetter colorSetter;
        int x, y, w, h;

        Feature(String name, BooleanSupplier getter, BoolSetter setter, boolean hasSettings,
                ColorGetter colorGetter, ColorSetter colorSetter) {
            this.name = name;
            this.getter = getter;
            this.setter = setter;
            this.hasSettings = hasSettings;
            this.colorGetter = colorGetter;
            this.colorSetter = colorSetter;
        }
    }

    private interface BoolSetter {
        void set(boolean v);
    }

    private interface ColorGetter {
        int get();
    }

    private interface ColorSetter {
        void set(int v);
    }

    private interface ValueSetter {
        void set(double v);
    }

    private static final class Slider {
        final String label;
        final DoubleSupplier getter;
        final ValueSetter setter;
        final double min;
        final double max;
        public float x, y, w, h;

        Slider(String label, DoubleSupplier getter, ValueSetter setter, double min, double max) {
            this.label = label;
            this.getter = getter;
            this.setter = setter;
            this.min = min;
            this.max = max;
        }

        double norm() {
            double n = (getter.getAsDouble() - min) / (max - min);
            if (n < 0) n = 0;
            if (n > 1) n = 1;
            return n;
        }

        void setNorm(double n) {
            if (n < 0) n = 0;
            if (n > 1) n = 1;
            setter.set(min + n * (max - min));
        }
    }
}
