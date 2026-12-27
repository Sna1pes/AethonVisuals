package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class AethonMenuScreen extends Screen {

    private interface BooleanSetter {
        void set(boolean value);
    }

    private record Feature(String label, BooleanSupplier getter, BooleanSetter setter, boolean hasSettings) {}

    // ===== Константы =====
    private static final int COL_COUNT = 5;
    private static final int COL_GAP = 6;
    private static final int ROW_H = 18;
    private static final int HEADER_H = 22;

    private static final int ACCENT = 0x00E5FF;
    private static final int ACCENT_SOLID = 0xFF000000 | ACCENT;
    private static final int COL_BG = 0xEE0D0D12;
    private static final int COL_BORDER = 0xFF2E3238;
    private static final int COL_WHITE = 0xFFFFFFFF;
    private static final int COL_GRAY = 0xFFA8B0B8;
    private static final int COL_DIM = 0xFF5C636B;
    private static final int COL_TRACK = 0xFF1A1E24;
    private static final int COL_KNOB_OFF = 0xFF7A828B;
    private static final int COL_HOVER = 0x14FFFFFF;

    private static final int POPUP_W = 210;
    private static final int POPUP_H = 72;

    private static final int SIZE_Y = 16;
    private static final int RADIUS_Y = 40;

    private static final int DRAG_NONE = 0;
    private static final int DRAG_SIZE = 1;
    private static final int DRAG_RADIUS = 2;

    private static final int SEARCH_W = 150;
    private static final int SEARCH_H = 16;

    private static final String[] COLUMN_TITLES = {"Combat", "Movement", "Render", "Player", "Misc"};

    private final List<List<Feature>> columns = new ArrayList<>();
    private int expandedColumn = -1;
    private int expandedFeature = -1;
    private int dragMode = DRAG_NONE;

    private String searchText = "";
    private boolean searchFocused = false;

    private final int[] colX = new int[COL_COUNT];
    private final int[] colY = new int[COL_COUNT];
    private final int[] colW = new int[COL_COUNT];
    private final int[] colH = new int[COL_COUNT];
    private final boolean[] colVisible = new boolean[COL_COUNT];

    private int popupX;
    private int popupY;
    private int searchX;
    private int searchY;

    public AethonMenuScreen(Screen parent) {
        super(Text.literal("AethonVisuals"));
    }

    @Override
    protected void init() {
        buildColumns();
        layout();
    }

    private void buildColumns() {
        columns.clear();
        for (int i = 0; i < COL_COUNT; i++) columns.add(new ArrayList<>());
        ModConfig c = ModConfig.get();

        // Combat — пока без модулей
        // Movement — пока без модулей
        // Render
        columns.get(2).add(new Feature("Entity Box", () -> c.entityBoxEnabled, v -> c.entityBoxEnabled = v, false));
        columns.get(2).add(new Feature("Full Bright", () -> c.fullBrightEnabled, v -> c.fullBrightEnabled = v, false));
        columns.get(2).add(new Feature("Interface", () -> c.interfaceEnabled, v -> c.interfaceEnabled = v, false));
        columns.get(2).add(new Feature("Item Physic", () -> c.itemPhysicsEnabled, v -> c.itemPhysicsEnabled = v, false));
        // Player
        columns.get(3).add(new Feature("Player Arrows", () -> c.arrowsEnabled, v -> c.arrowsEnabled = v, true));
        // Misc — пока без модулей
    }

    private boolean matches(Feature f) {
        if (searchText.isEmpty()) return true;
        return f.label().toLowerCase().contains(searchText.toLowerCase());
    }

    private void layout() {
        int cw = MathHelper.clamp((this.width - 24 - COL_GAP * (COL_COUNT - 1)) / COL_COUNT, 80, 118);
        int total = cw * COL_COUNT + COL_GAP * (COL_COUNT - 1);
        int startX = (this.width - total) / 2;

        boolean filtering = !searchText.isEmpty();
        for (int i = 0; i < COL_COUNT; i++) {
            int rows = 0;
            for (Feature f : columns.get(i)) {
                if (matches(f)) rows++;
            }
            colVisible[i] = !filtering || rows > 0;
            colW[i] = cw;
            colX[i] = startX + i * (cw + COL_GAP);
            int visibleRows = filtering ? rows : Math.max(rows, 1);
            int h = HEADER_H + visibleRows * ROW_H + 6;
            colY[i] = Math.max(6, (this.height - SEARCH_H - 30 - h) / 2);
            colH[i] = h;
        }

        searchX = (this.width - SEARCH_W) / 2;
        searchY = this.height - SEARCH_H - 8;
    }

    private static boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ===== Отрисовка =====

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        layout();
        TextRenderer tr = getTextRenderer();

        for (int i = 0; i < COL_COUNT; i++) {
            if (colVisible[i]) drawColumn(context, tr, i, mouseX, mouseY);
        }

        if (expandedColumn >= 0) {
            drawPopup(context, tr, mouseX, mouseY);
        }

        drawSearchBar(context, tr);
    }

    private void drawColumn(DrawContext context, TextRenderer tr, int index, int mouseX, int mouseY) {
        int x = colX[index];
        int y = colY[index];
        int w = colW[index];
        int h = colH[index];

        fillRounded(context, x, y, w, h, COL_BG);
        drawFrame(context, x, y, w, h);

        // Заголовок колонки и акцентная линия под ним
        context.drawText(tr, COLUMN_TITLES[index], x + 8, y + 7, COL_WHITE, true);
        context.fill(x, y + HEADER_H - 2, x + w, y + HEADER_H, 0xB0000000 | ACCENT);

        boolean filtering = !searchText.isEmpty();
        List<Feature> feats = columns.get(index);
        if (!filtering && feats.isEmpty()) {
            context.drawText(tr, "пусто", x + 8, y + HEADER_H + 4, COL_DIM, true);
            return;
        }

        int j = 0;
        for (Feature f : feats) {
            if (!matches(f)) continue;
            int rowY = y + HEADER_H + 3 + j * ROW_H;
            boolean hovered = inRect(mouseX, mouseY, x, rowY, w, ROW_H);
            if (hovered) {
                context.fill(x, rowY, x + w, rowY + ROW_H, COL_HOVER);
            }

            boolean on = f.getter() != null && f.getter().getAsBoolean();
            context.drawText(tr, f.label(), x + 8, rowY + 5, on ? COL_WHITE : COL_DIM, true);

            if (f.hasSettings()) {
                context.drawText(tr, "•••", x + w - 40, rowY + 5, COL_DIM, true);
            }
            drawToggle(context, on, x + w - 6, rowY + 4, ACCENT);
            j++;
        }
    }

    private void drawPopup(DrawContext context, TextRenderer tr, int mouseX, int mouseY) {
        ModConfig config = ModConfig.get();
        popupX = (this.width - POPUP_W) / 2;
        popupY = Math.max(6, (this.height - POPUP_H) / 2);
        int x = popupX + 10;
        int y = popupY;

        fillRounded(context, popupX, popupY, POPUP_W, POPUP_H, COL_BG);
        drawFrame(context, popupX, popupY, POPUP_W, POPUP_H);

        Feature f = columns.get(expandedColumn).get(expandedFeature);
        context.drawText(tr, f.label(), popupX + 10, popupY + 6, COL_WHITE, true);
        context.fill(popupX, popupY + HEADER_H - 4, popupX + POPUP_W, popupY + HEADER_H - 2, 0xB0000000 | ACCENT);

        drawSliderAt(context, "Size", pct(config.arrowsSize), x, y + SIZE_Y + 6,
                sliderT(config.arrowsSize, 0.5f, 3.0f), COL_WHITE, dragMode == DRAG_SIZE);
        drawSliderAt(context, "Radius", pct(config.arrowsRadius), x, y + RADIUS_Y + 6,
                sliderT(config.arrowsRadius, 0.4f, 1.5f), COL_WHITE, dragMode == DRAG_RADIUS);
    }

    private void drawSearchBar(DrawContext context, TextRenderer tr) {
        fillRounded(context, searchX, searchY, SEARCH_W, SEARCH_H, COL_BG);
        drawFrame(context, searchX, searchY, SEARCH_W, SEARCH_H);

        if (searchText.isEmpty()) {
            context.drawText(tr, "Поиск по модулям", searchX + 6, searchY + 4, COL_DIM, true);
        } else {
            context.drawText(tr, searchText, searchX + 6, searchY + 4, COL_WHITE, true);
            if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
                int tw = tr.getWidth(searchText);
                context.fill(searchX + 6 + tw, searchY + 3, searchX + 7 + tw, searchY + 13, COL_WHITE);
            }
        }
    }

    private void drawSliderAt(DrawContext context, String label, String value, int x, int y, float t, int valueColor, boolean active) {
        TextRenderer tr = getTextRenderer();
        context.drawText(tr, label, x, y, COL_GRAY, true);
        int vw = tr.getWidth(value);
        context.drawText(tr, value, popupX + POPUP_W - 10 - vw, y, active ? ACCENT_SOLID : valueColor, true);

        int ty = y + 12;
        context.fill(x, ty, x + trackW(), ty + 5, COL_TRACK);
        int kx = x + (int) (t * (trackW() - 5));
        int fillPart = active ? ACCENT_SOLID : 0xC0000000 | ACCENT;
        context.fill(x, ty, kx + 2, ty + 5, fillPart);
        context.fill(kx - 4, ty - 5, kx + 9, ty + 10, 0x33000000 | ACCENT);
        context.fill(kx, ty - 3, kx + 5, ty + 8, ACCENT_SOLID);
    }

    private static int trackW() {
        return POPUP_W - 20;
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

    // Скругление углов без новых API: основная полоса + две подрезанные сверху и снизу
    private void fillRounded(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y + 2, x + w, y + h - 2, color);
        context.fill(x + 2, y, x + w - 2, y + h, color);
    }

    private void drawFrame(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y + 2, x + 1, y + h - 2, COL_BORDER);
        context.fill(x + w - 1, y + 2, x + w, y + h - 2, COL_BORDER);
        context.fill(x + 2, y, x + w - 2, y + 1, COL_BORDER);
        context.fill(x + 2, y + h - 1, x + w - 2, y + h, COL_BORDER);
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

    // ===== Ввод =====

    private void applySlider(int mode, int mx) {
        ModConfig config = ModConfig.get();
        float t = MathHelper.clamp((mx - (popupX + 10)) / (float) trackW(), 0.0f, 1.0f);
        if (mode == DRAG_SIZE) {
            config.arrowsSize = snap(0.5f, 3.0f, 0.25f, t);
        } else if (mode == DRAG_RADIUS) {
            config.arrowsRadius = snap(0.4f, 1.5f, 0.1f, t);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();
        int button = click.button();

        ModConfig config = ModConfig.get();

        popupX = (this.width - POPUP_W) / 2;
        popupY = Math.max(6, (this.height - POPUP_H) / 2);

        // Открытый попап настроек обрабатывается первым
        if (expandedColumn >= 0) {
            if (inRect(mx, my, popupX, popupY, POPUP_W, POPUP_H) && button == 0) {
                if (inRect(mx, my, popupX + 10, popupY + SIZE_Y + 4, trackW(), 24)) {
                    dragMode = DRAG_SIZE;
                    applySlider(DRAG_SIZE, mx);
                    return true;
                }
                if (inRect(mx, my, popupX + 10, popupY + RADIUS_Y + 4, trackW(), 24)) {
                    dragMode = DRAG_RADIUS;
                    applySlider(DRAG_RADIUS, mx);
                    return true;
                }
                return true;
            }
            // Клик мимо попапа — просто закрываем попап
            expandedColumn = -1;
            expandedFeature = -1;
            return true;
        }

        // Строка поиска
        if (inRect(mx, my, searchX, searchY, SEARCH_W, SEARCH_H)) {
            searchFocused = true;
            return true;
        }
        searchFocused = false;

        // Клик мимо всех колонок — закрыть меню
        boolean insideAnyColumn = false;
        for (int i = 0; i < COL_COUNT; i++) {
            if (colVisible[i] && inRect(mx, my, colX[i], colY[i], colW[i], colH[i])) {
                insideAnyColumn = true;
                break;
            }
        }
        if (!insideAnyColumn) {
            close();
            return true;
        }

        // Строки колонок (с учётом фильтра поиска)
        for (int i = 0; i < COL_COUNT; i++) {
            if (!colVisible[i]) continue;
            List<Feature> feats = columns.get(i);
            int j = 0;
            for (Feature f : feats) {
                if (!matches(f)) continue;
                int rowY = colY[i] + HEADER_H + 3 + j * ROW_H;
                if (inRect(mx, my, colX[i], rowY, colW[i], ROW_H)) {
                    if (button == 1 && f.hasSettings()) {
                        expandedColumn = i;
                        expandedFeature = j;
                        return true;
                    }
                    if (button == 0 && f.hasSettings() && mx >= colX[i] + colW[i] - 44 && mx < colX[i] + colW[i] - 30) {
                        expandedColumn = i;
                        expandedFeature = j;
                        return true;
                    }
                    if (button == 0 && f.getter() != null) {
                        f.setter().set(!f.getter().getAsBoolean());
                        ModConfig.save();
                        return true;
                    }
                }
                j++;
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused) {
            if (chr >= 32 && chr != 127) {
                searchText += chr;
                layout();
            }
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchText.isEmpty()) {
                searchText = searchText.substring(0, searchText.length() - 1);
                layout();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                searchFocused = false;
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragMode != DRAG_NONE) {
            int mx = (int) click.x();
            applySlider(dragMode, mx);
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
