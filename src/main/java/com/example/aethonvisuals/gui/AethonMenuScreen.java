package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class AethonMenuScreen extends Screen {

    private static final int BG = 0xE0101014;
    private static final int PANEL_BG = 0xF01A1A21;
    private static final int BORDER = 0xFF3A3A46;
    private static final int ACCENT = 0xFF55FFFF;
    private static final int FG = 0xFFF0F0F4;
    private static final int FG_DIM = 0xFF9A9AA6;
    private static final int ITEM_BG = 0xFF23232B;

    private static final int PANEL_W = 118;
    private static final int ITEM_H = 16;
    private static final int SEARCH_H = 16;

    private static class Module {
        final String name;
        final String column;
        final Supplier<Boolean> get;
        final Consumer<Boolean> set;
        final int popup;
        int vx, vy;
        boolean shown;

        Module(String name, String column, Supplier<Boolean> get, Consumer<Boolean> set, int popup) {
            this.name = name;
            this.column = column;
            this.get = get;
            this.set = set;
            this.popup = popup;
        }
    }

    private static class Slider {
        final String label;
        final float min, max;
        final Supplier<Float> get;
        final Consumer<Float> set;
        float x, y, w;
        final float h = 14.0f;

        Slider(String label, float min, float max, Supplier<Float> get, Consumer<Float> set) {
            this.label = label;
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
        }

        float norm() {
            float n = (get.get() - min) / (max - min);
            if (n < 0.0f) n = 0.0f;
            if (n > 1.0f) n = 1.0f;
            return n;
        }

        void setNorm(float n) {
            if (n < 0.0f) n = 0.0f;
            if (n > 1.0f) n = 1.0f;
            set.accept(min + (max - min) * n);
            ModConfig.save();
        }
    }

    private final List<Module> modules = new ArrayList<>();
    private TextFieldWidget searchBox;
    private String filter = "";
    private int centerX, top, panelH, totalW;

    private Module popupModule = null;
    private int px, py;
    private final List<Slider> sliders = new ArrayList<>();

    private boolean paletteOpen = false;
    private Consumer<Integer> paletteTarget = null;
    private float hue = 0.5f, sat = 0.0f, val = 1.0f;
    private boolean draggingHue = false, draggingSV = false;
    private int palX, palY;
    private int swatchX, swatchY;

    public AethonMenuScreen() {
        super(Text.literal("AethonVisuals"));
    }

    @Override
    protected void init() {
        ModConfig cfg = ModConfig.get();
        modules.clear();
        modules.add(new Module("Player Arrows", "Combat", () -> cfg.arrowsEnabled, v -> cfg.arrowsEnabled = v, 1));
        modules.add(new Module("No Delay", "Movement", () -> cfg.noDelayEnabled, v -> cfg.noDelayEnabled = v, 0));
        modules.add(new Module("China Hat", "Render", () -> cfg.chinaHatEnabled, v -> cfg.chinaHatEnabled = v, 2));
        modules.add(new Module("Entity Box", "Render", () -> cfg.entityBoxEnabled, v -> cfg.entityBoxEnabled = v, 0));
        modules.add(new Module("Full Bright", "Render", () -> cfg.fullBrightEnabled, v -> cfg.fullBrightEnabled = v, 0));
        modules.add(new Module("Item Physic", "Render", () -> cfg.itemPhysicsEnabled, v -> cfg.itemPhysicsEnabled = v, 0));
        modules.add(new Module("Interface", "Misc", () -> cfg.interfaceEnabled, v -> cfg.interfaceEnabled = v, 0));

        totalW = 4 * PANEL_W + 3 * 8;
        panelH = 4 * ITEM_H + 26;
        centerX = (this.width - totalW) / 2;
        top = (this.height - panelH - SEARCH_H - 30) / 2;

        searchBox = new TextFieldWidget(this.textRenderer, centerX, top + panelH + 12, totalW, SEARCH_H, Text.literal("Поиск"));
        searchBox.setMaxLength(32);
        searchBox.setText("");
        searchBox.setChangedListener(s -> filter = s == null ? "" : s);
        this.addSelectableChild(searchBox);
        this.setFocused(searchBox);
    }

    private boolean matches(String name) {
        if (filter == null || filter.isEmpty()) return true;
        return name.toLowerCase().contains(filter.toLowerCase());
    }

    private boolean inBox(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y + 1, x + 1, y + h - 1, color);
        context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private void toggle(Module m, boolean on) {
        m.set.accept(on);
        ModConfig.save();
    }

    private int popupHeight() {
        return 22 + sliders.size() * 18 + 20;
    }

    private void openPopup(Module m) {
        popupModule = m;
        sliders.clear();
        ModConfig cfg = ModConfig.get();
        if (m.name.equals("Player Arrows")) {
            sliders.add(new Slider("Size", 0.5f, 3.0f, () -> cfg.arrowsSize, v -> cfg.arrowsSize = v));
            sliders.add(new Slider("Radius", 0.4f, 1.5f, () -> cfg.arrowsRadius, v -> cfg.arrowsRadius = v));
        }
        px = this.width / 2 - 75;
        py = this.height / 2 - 60;
        swatchX = 0;
        swatchY = 0;
        paletteOpen = false;
    }

    private void closePopup() {
        popupModule = null;
        sliders.clear();
        activeSlider = null;
        paletteOpen = false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, BG);

        String title = "AethonVisuals";
        context.drawText(this.textRenderer, title, this.width / 2 - this.textRenderer.getWidth(title) / 2, top - 18, ACCENT, true);

        String[] columns = {"Combat", "Movement", "Render", "Misc"};
        for (int c = 0; c < 4; c++) {
            int x0 = centerX + c * (PANEL_W + 8);
            drawBorder(context, x0, top, PANEL_W, panelH, BORDER);
            context.fill(x0 + 1, top + 1, x0 + PANEL_W - 1, top + 15, PANEL_BG);
            context.drawText(this.textRenderer, columns[c], x0 + 6, top + 5, ACCENT, false);
        }

        for (int c = 0; c < 4; c++) {
            String col = columns[c];
            int x0 = centerX + c * (PANEL_W + 8);
            int y = top + 19;
            for (Module m : modules) {
                m.shown = m.column.equals(col) && matches(m.name);
                if (!m.shown) continue;
                drawBorder(context, x0 + 4, y, PANEL_W - 8, ITEM_H, BORDER);
                boolean on = m.get.get();
                context.fill(x0 + 6, y + 4, x0 + 14, y + 12, on ? ACCENT : FG_DIM);
                context.drawText(this.textRenderer, m.name, x0 + 18, y + 5, on ? FG : FG_DIM, false);
                if (m.popup > 0) {
                    context.drawText(this.textRenderer, "...", x0 + PANEL_W - 16, y + 5, FG_DIM, false);
                }
                m.vx = x0 + 4;
                m.vy = y;
                y += ITEM_H + 2;
            }
        }

        if (popupModule != null) {
            drawPopup(context, mouseX, mouseY);
        }
        if (paletteOpen) {
            drawPalette(context, mouseX, mouseY);
        }

        searchBox.render(context, mouseX, mouseY, delta);
        drawBorder(context, centerX - 1, top + panelH + 11, totalW + 2, SEARCH_H + 2, this.getFocused() == searchBox ? ACCENT : BORDER);
    }

    private void drawPopup(DrawContext context, int mouseX, int mouseY) {
        int pw = 150;
        int ph = popupHeight();
        context.fill(px, py, px + pw, py + ph, PANEL_BG);
        drawBorder(context, px, py, pw, ph, ACCENT);
        context.drawText(this.textRenderer, popupModule.name, px + 6, py + 4, FG, true);

        int y = py + 16;
        for (Slider s : sliders) {
            s.x = px + 8;
            s.y = y;
            s.w = pw - 16;
            context.fill((int) s.x, (int) s.y, (int) (s.x + s.w), (int) (s.y + s.h), ITEM_BG);
            float n = s.norm();
            int fillW = (int) (s.w * n);
            context.fill((int) s.x, (int) s.y, (int) s.x + fillW, (int) (s.y + s.h), 0x6055FFFF);
            context.fill((int) (s.x + s.w * n) - 2, (int) s.y, (int) (s.x + s.w * n) + 2, (int) (s.y + s.h), 0xFFFFFFFF);
            String value = String.format("%.2f", s.get.get());
            context.drawText(this.textRenderer, s.label, (int) s.x + 4, (int) s.y + 4, FG, false);
            context.drawText(this.textRenderer, value, (int) (s.x + s.w) - this.textRenderer.getWidth(value) - 4, (int) s.y + 4, FG_DIM, false);
            y += 18;
        }

        if (popupModule.popup == 1) {
            swatchX = px + 8;
            swatchY = py + 16 + sliders.size() * 18 + 2;
            int color = ModConfig.get().arrowsColor;
            context.fill(swatchX, swatchY, swatchX + pw - 16, swatchY + 16, color);
            drawBorder(context, swatchX, swatchY, pw - 16, 16, BORDER);
            context.drawText(this.textRenderer, "Цвет", swatchX + 6, swatchY + 5, FG, false);
        }
    }

    private void openPalette(Consumer<Integer> target, int current) {
        paletteTarget = target;
        int r = (current >> 16) & 0xFF;
        int g = (current >> 8) & 0xFF;
        int b = current & 0xFF;
        float[] hsv = rgbToHsv(r, g, b);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        paletteOpen = true;
        palX = this.width / 2 - 59;
        palY = this.height / 2 - 73;
    }

    private void applyPalette() {
        if (paletteTarget != null) {
            paletteTarget.accept(0xFF000000 | hsvToRgb(hue, sat, val));
            ModConfig.save();
        }
    }

    private void updateSV(double mx, double my, int sx, int sy, int size) {
        sat = clamp01((float) ((mx - sx) / (double) (size - 1)));
        val = clamp01(1.0f - (float) ((my - sy) / (double) (size - 1)));
        applyPalette();
    }

    private void drawPalette(DrawContext context, int mouseX, int mouseY) {
        int pw = 118;
        int ph = 146;
        context.fill(palX, palY, palX + pw, palY + ph, PANEL_BG);
        drawBorder(context, palX, palY, pw, ph, ACCENT);
        context.drawText(this.textRenderer, "Палитра", palX + 6, palY + 4, FG, true);

        int sx = palX + 8;
        int sy = palY + 16;
        int size = 100;
        int step = 10;
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 10; j++) {
                float ss = i / 9.0f;
                float vv = 1.0f - j / 9.0f;
                int c = 0xFF000000 | hsvToRgb(hue, ss, vv);
                context.fill(sx + i * step, sy + j * step, sx + (i + 1) * step, sy + (j + 1) * step, c);
            }
        }
        int cx = sx + (int) (sat * (size - 1));
        int cy = sy + (int) ((1.0f - val) * (size - 1));
        drawBorder(context, cx - 2, cy - 2, 5, 5, 0xFFFFFFFF);

        int hy = sy + size + 6;
        for (int i = 0; i < 20; i++) {
            float hh = i / 19.0f;
            int c = 0xFF000000 | hsvToRgb(hh, 1.0f, 1.0f);
            context.fill(sx + i * 5, hy, sx + (i + 1) * 5, hy + 10, c);
        }
        int hx = sx + (int) (hue * (size - 1));
        drawBorder(context, hx - 1, hy - 1, 3, 12, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();

        if (paletteOpen) {
            int sx = palX + 8;
            int sy = palY + 16;
            int size = 100;
            if (mx >= sx && mx <= sx + size && my >= sy && my <= sy + size) {
                draggingSV = true;
                updateSV(mx, my, sx, sy, size);
                return true;
            }
            int hy = sy + size + 6;
            if (mx >= sx && mx <= sx + size && my >= hy && my <= hy + 10) {
                draggingHue = true;
                hue = clamp01((float) ((mx - sx) / (double) (size - 1)));
                applyPalette();
                return true;
            }
            if (!inBox(mx, my, palX, palY, 118, 146)) {
                paletteOpen = false;
                return true;
            }
            return true;
        }

        if (popupModule != null) {
            for (Slider s : sliders) {
                if (inBox(mx, my, s.x, s.y, s.w, s.h)) {
                    activeSlider = s;
                    s.setNorm((float) ((mx - s.x) / s.w));
                    return true;
                }
            }
            if (popupModule.popup == 1 && inBox(mx, my, swatchX, swatchY, 134, 16)) {
                openPalette(c -> ModConfig.get().arrowsColor = c, ModConfig.get().arrowsColor);
                return true;
            }
            if (!inBox(mx, my, px, py, 150, popupHeight())) {
                closePopup();
                return true;
            }
            return true;
        }

        for (Module m : modules) {
            if (m.shown && inBox(mx, my, m.vx, m.vy, PANEL_W - 8, ITEM_H)) {
                if (button == 0) {
                    toggle(m, !m.get.get());
                } else if (button == 1 && m.popup > 0) {
                    openPopup(m);
                }
                return true;
            }
        }

        if (inBox(mx, my, centerX, top + panelH + 12, totalW, SEARCH_H)) {
            this.setFocused(searchBox);
            return searchBox.mouseClicked(click, doubled);
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        double mx = click.x();
        double my = click.y();
        if (draggingSV) {
            updateSV(mx, my, palX + 8, palY + 16, 100);
            return true;
        }
        if (draggingHue) {
            hue = clamp01((float) ((mx - (palX + 8)) / 99.0));
            applyPalette();
            return true;
        }
        if (activeSlider != null) {
            activeSlider.setNorm((float) ((mx - activeSlider.x) / activeSlider.w));
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        draggingSV = false;
        draggingHue = false;
        activeSlider = null;
        return super.mouseReleased(click);
    }

    private static float clamp01(float v) {
        if (v < 0.0f) return 0.0f;
        if (v > 1.0f) return 1.0f;
        return v;
    }

    private static int hsvToRgb(float h, float s, float v) {
        int r, g, b;
        float f = h * 6.0f;
        int i = (int) Math.floor(f);
        float p = f - i;
        float q = 1.0f - s;
        float t = 1.0f - s * p;
        switch (i % 6) {
            case 0: r = (int) (v * 255); g = (int) (v * t * 255); b = (int) (v * q * 255); break;
            case 1: r = (int) (v * t * 255); g = (int) (v * 255); b = (int) (v * q * 255); break;
            case 2: r = (int) (v * q * 255); g = (int) (v * 255); b = (int) (v * t * 255); break;
            case 3: r = (int) (v * q * 255); g = (int) (v * t * 255); b = (int) (v * 255); break;
            case 4: r = (int) (v * t * 255); g = (int) (v * q * 255); b = (int) (v * 255); break;
            default: r = (int) (v * 255); g = (int) (v * q * 255); b = (int) (v * t * 255); break;
        }
        r = Math.max(0, Math.min(255, r));
        g = Math.max(0, Math.min(255, g));
        b = Math.max(0, Math.min(255, b));
        return (r << 16) | (g << 8) | b;
    }

    private static float[] rgbToHsv(int r, int g, int b) {
        float rf = r / 255.0f;
        float gf = g / 255.0f;
        float bf = b / 255.0f;
        float max = Math.max(rf, Math.max(gf, bf));
        float min = Math.min(rf, Math.min(gf, bf));
        float d = max - min;
        float h;
        if (d <= 0.0f) {
            h = 0.0f;
        } else if (max == rf) {
            h = ((gf - bf) / d) % 6.0f;
        } else if (max == gf) {
            h = (bf - rf) / d + 2.0f;
        } else {
            h = (rf - gf) / d + 4.0f;
        }
        h = h / 6.0f;
        if (h < 0.0f) h += 1.0f;
        float s = max <= 0.0f ? 0.0f : d / max;
        return new float[]{h, s, max};
    }
}
