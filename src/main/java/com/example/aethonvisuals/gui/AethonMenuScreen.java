package com.example.aethonvisuals.gui;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AethonMenuScreen extends Screen {

    private static final int BG = 0xE0101014;
    private static final int PANEL = 0xF016161C;
    private static final int PANEL_2 = 0xFF1E1E26;
    private static final int ROW_OFF = 0xFF14141B;
    private static final int ACCENT = 0xFF7B61FF;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFF9A9AA8;
    private static final int MARKER = 0xFFFF2020;

    private static final int COL_W = 112;
    private static final int ROW_H = 18;
    private static final int COL_GAP = 8;
    private static final int HEAD = 30;

    private static final String[] CATEGORIES = {"Combat", "Movement", "Render", "Player", "Misc"};

    private static class Module {
        final String name;
        final String category;
        boolean enabled = false;
        final Map<String, float[]> settings = new LinkedHashMap<>();

        Module(String name, String category) {
            this.name = name;
            this.category = category;
        }

        void set(String label, float min, float max, float val) {
            settings.put(label, new float[]{min, max, val});
        }
    }

    private static class Slider {
        final String label;
        final int x;
        final int y;
        final int w;
        final float min;
        final float max;
        final float[] cur;

        Slider(String label, int x, int y, int w, float min, float max, float[] cur) {
            this.label = label;
            this.x = x;
            this.y = y;
            this.w = w;
            this.min = min;
            this.max = max;
            this.cur = cur;
        }

        float norm() {
            return (cur[2] - min) / (max - min);
        }

        void setNorm(float n) {
            n = Math.max(0.0f, Math.min(1.0f, n));
            cur[2] = min + n * (max - min);
        }
    }

    private final List<Module> modules = new ArrayList<>();
    private final Map<Module, int[]> rowRects = new LinkedHashMap<>();
    private final List<Slider> sliders = new ArrayList<>();

    private String search = "";
    private boolean searchFocused = false;
    private Module settingsModule = null;
    private Slider activeSlider = null;
    private boolean renderPrinted = false;

    private int gridX;
    private int gridY;
    private int searchX;
    private int searchY;
    private int searchW = 220;
    private int searchH = 16;
    private int closeX;
    private int closeY = 6;
    private int panelX;
    private int panelW = 150;

    public AethonMenuScreen() {
        super(Text.literal("AethonVisuals"));
        System.out.println("[AETHON] Screen created");

        Module m;

        m = new Module("KillAura", "Combat");
        m.set("Range", 3.0f, 8.0f, 4.5f);
        m.set("Speed", 1.0f, 20.0f, 10.0f);
        modules.add(m);

        m = new Module("HitMarkers", "Combat");
        m.set("Size", 1.0f, 5.0f, 3.0f);
        modules.add(m);

        m = new Module("Velocity", "Combat");
        m.set("Horizontal", 0.0f, 100.0f, 90.0f);
        m.set("Vertical", 0.0f, 100.0f, 90.0f);
        modules.add(m);

        m = new Module("AutoClicker", "Combat");
        m.set("CPS", 1.0f, 20.0f, 8.0f);
        modules.add(m);

        m = new Module("NoDelay", "Movement");
        m.set("Delay", 0.0f, 100.0f, 0.0f);
        modules.add(m);

        m = new Module("Sprint", "Movement");
        modules.add(m);

        m = new Module("Speed", "Movement");
        m.set("Multiplier", 1.0f, 5.0f, 2.0f);
        modules.add(m);

        m = new Module("Fly", "Movement");
        m.set("Speed", 1.0f, 10.0f, 5.0f);
        modules.add(m);

        m = new Module("Entity Box", "Render");
        m.set("Red", 0.0f, 255.0f, 255.0f);
        m.set("Green", 0.0f, 255.0f, 80.0f);
        m.set("Blue", 0.0f, 255.0f, 80.0f);
        modules.add(m);

        m = new Module("Full Bright", "Render");
        m.set("Brightness", 1.0f, 20.0f, 15.0f);
        modules.add(m);

        m = new Module("Interface", "Render");
        m.set("Scale", 50.0f, 200.0f, 100.0f);
        modules.add(m);

        m = new Module("Item Physics", "Render");
        m.set("Force", 1.0f, 10.0f, 5.0f);
        modules.add(m);

        m = new Module("China Hat", "Render");
        m.set("Size", 1.0f, 5.0f, 3.0f);
        m.set("Red", 0.0f, 255.0f, 123.0f);
        m.set("Green", 0.0f, 255.0f, 97.0f);
        m.set("Blue", 0.0f, 255.0f, 255.0f);
        modules.add(m);

        m = new Module("Aura", "Render");
        m.set("Red", 0.0f, 255.0f, 170.0f);
        m.set("Green", 0.0f, 255.0f, 60.0f);
        m.set("Blue", 0.0f, 255.0f, 255.0f);
        modules.add(m);

        m = new Module("Arrows", "Render");
        m.set("Size", 1.0f, 5.0f, 3.0f);
        modules.add(m);

        m = new Module("HUD Arrows", "Render");
        m.set("Size", 1.0f, 5.0f, 3.0f);
        modules.add(m);

        m = new Module("Fast Place", "Player");
        m.set("Delay", 0.0f, 10.0f, 0.0f);
        modules.add(m);

        m = new Module("No Fall", "Player");
        modules.add(m);

        m = new Module("Auto Tool", "Player");
        modules.add(m);

        m = new Module("No Rotate", "Player");
        modules.add(m);

        m = new Module("FPS Display", "Misc");
        modules.add(m);

        m = new Module("Friend Manager", "Misc");
        modules.add(m);

        m = new Module("Spammer", "Misc");
        m.set("Delay", 1.0f, 30.0f, 5.0f);
        modules.add(m);
    }

    @Override
    protected void init() {
        System.out.println("[AETHON] init called");
        int cols = CATEGORIES.length;
        int totalW = cols * COL_W + (cols - 1) * COL_GAP;
        gridX = (this.width - totalW) / 2;
        gridY = HEAD + 10;
        searchX = (this.width - searchW) / 2;
        searchY = 6;
        closeX = this.width - 20;
        panelX = this.width - panelW - 10;
        rebuildSliders();
    }

    private List<Module> visible(String category) {
        List<Module> out = new ArrayList<>();
        String q = search.toLowerCase();
        for (Module mod : modules) {
            if (mod.category.equals(category) && mod.name.toLowerCase().contains(q)) {
                out.add(mod);
            }
        }
        return out;
    }

    private int colHeight(String category) {
        return 24 + visible(category).size() * ROW_H + 6;
    }

    private void openSettings(Module mod) {
        settingsModule = (settingsModule == mod) ? null : mod;
        rebuildSliders();
    }

    private void rebuildSliders() {
        sliders.clear();
        if (settingsModule == null) {
            return;
        }
        int sy = gridY + 26;
        for (Map.Entry<String, float[]> e : settingsModule.settings.entrySet()) {
            sliders.add(new Slider(e.getKey(), panelX + 10, sy, panelW - 20, e.getValue()[0], e.getValue()[1], e.getValue()));
            sy += 26;
        }
    }

    private static String fmt(float v) {
        if (v == Math.floor(v)) {
            return String.valueOf((int) v);
        }
        return String.format("%.1f", v);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (!renderPrinted) {
            System.out.println("[AETHON] render called");
            renderPrinted = true;
        }
        context.fill(0, 0, this.width, 4, MARKER);
        context.drawText(this.textRenderer, "AETHON", 8, 8, 0xFFFFFF40, true);

        context.fill(0, 0, this.width, this.height, BG);

        context.fill(searchX - 1, searchY - 1, searchX + searchW + 1, searchY + searchH + 1, PANEL_2);
        context.fill(searchX, searchY, searchX + searchW, searchY + searchH, PANEL);
        String searchLabel = searchFocused ? ("Search: " + search + "|") : ("Search: " + search);
        context.drawText(this.textRenderer, searchLabel, searchX + 6, searchY + 4, TEXT, false);

        context.fill(closeX, closeY, closeX + 14, closeY + 14, PANEL_2);
        context.drawText(this.textRenderer, "X", closeX + 4, closeY + 3, TEXT_DIM, false);

        rowRects.clear();

        for (int i = 0; i < CATEGORIES.length; i++) {
            String cat = CATEGORIES[i];
            int cx = gridX + i * (COL_W + COL_GAP);
            List<Module> mods = visible(cat);
            int ch = 24 + mods.size() * ROW_H + 6;

            context.fill(cx, gridY, cx + COL_W, gridY + ch, PANEL);
            context.fill(cx, gridY, cx + COL_W, gridY + 18, PANEL_2);
            context.drawText(this.textRenderer, cat, cx + 8, gridY + 5, ACCENT, true);

            for (int r = 0; r < mods.size(); r++) {
                Module mod = mods.get(r);
                int rx = cx + 4;
                int ry = gridY + 22 + r * ROW_H;
                int rw = COL_W - 8;
                int rh = ROW_H - 4;

                rowRects.put(mod, new int[]{rx, ry, rw, rh});

                if (mod.enabled) {
                    context.fill(rx, ry, rx + rw, ry + rh, ACCENT);
                } else {
                    context.fill(rx, ry, rx + rw, ry + rh, ROW_OFF);
                }
                context.drawText(this.textRenderer, mod.name, rx + 5, ry + 5, mod.enabled ? TEXT : TEXT_DIM, false);
            }
        }

        if (settingsModule != null) {
            int panelH = 30 + sliders.size() * 26 + 8;
            context.fill(panelX, gridY, panelX + panelW, gridY + panelH, PANEL);
            context.fill(panelX, gridY, panelX + panelW, gridY + 20, PANEL_2);
            context.drawText(this.textRenderer, settingsModule.name, panelX + 8, gridY + 6, ACCENT, true);

            for (Slider s : sliders) {
                context.drawText(this.textRenderer, s.label + ": " + fmt(s.cur[2]), s.x, s.y, TEXT, false);
                context.fill(s.x, s.y + 12, s.x + s.w, s.y + 14, 0xFF2A2A33);
                int hx = s.x + (int) (s.norm() * (s.w - 4));
                context.fill(hx, s.y + 9, hx + 4, s.y + 17, ACCENT);
            }
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();

        if (mx >= closeX && mx <= closeX + 14 && my >= closeY && my <= closeY + 14) {
            this.close();
            return true;
        }

        if (button == 0) {
            if (mx >= searchX && mx <= searchX + searchW && my >= searchY && my <= searchY + searchH) {
                searchFocused = true;
                return true;
            }
            searchFocused = false;

            for (Map.Entry<Module, int[]> e : rowRects.entrySet()) {
                int[] r = e.getValue();
                if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                    e.getKey().enabled = !e.getKey().enabled;
                    return true;
                }
            }

            for (Slider s : sliders) {
                if (mx >= s.x && mx <= s.x + s.w && my >= s.y && my <= s.y + 18) {
                    activeSlider = s;
                    s.setNorm((float) ((mx - s.x) / s.w));
                    return true;
                }
            }
        } else if (button == 1) {
            for (Map.Entry<Module, int[]> e : rowRects.entrySet()) {
                int[] r = e.getValue();
                if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                    openSettings(e.getKey());
                    return true;
                }
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (activeSlider != null) {
            activeSlider.setNorm((float) ((click.x() - activeSlider.x) / activeSlider.w));
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        activeSlider = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused) {
            search = search + chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }
}
