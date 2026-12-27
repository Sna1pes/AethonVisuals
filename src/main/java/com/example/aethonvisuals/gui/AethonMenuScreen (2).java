package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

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
    private static final int POPUP_ARROWS_H = 58;

    private static final int SIZE_Y = 6;
    private static final int RADIUS_Y = 30;

    private static final int DRAG_NONE = 0;
    private static final int DRAG_SIZE = 4;
    private static final int DRAG_RADIUS = 5;

    private static final String[] COLUMN_TITLES = {"Combat", "Movement", "Render", "Player", "Misc"};

    private final List<List<Feature>> columns = new ArrayList<>();
    private int expandedColumn = -1;
    private int expandedFeature = -1;
    private int dragMode = DRAG_NONE;
    private String searchText = "";

    private TextFieldWidget searchBox;

    private final int[] colX = new int[COL_COUNT];
    private final int[] colY = new int[COL_COUNT];
    private final int[] colW = new int[COL_COUNT];
    private final int[] colH = new int[COL_COUNT];

    private int popupX;
    private int popupY;

    public AethonMenuScreen(Screen parent) {
        super(Text.literal("AethonVisuals"));
    }

    @Override
    protected void init() {
        buildColumns();
        layout();

        if (searchBox == null) {
            int sw = Math.min(200, this.width - 40);
            searchBox = new TextFieldWidget(this.textRenderer,
                    (this.width - sw) / 2, this.height - 26, sw, 16, Text.literal("aethonvisuals.search"));
            searchBox.setMaxLength(24);
            searchBox.setChangedListener(s -> searchText = s);
            this.addSelectableChild(searchBox);
        } else {
            searchBox.setX((this.width - searchBox.getWidth()) / 2);
            searchBox.setY(this.height - 26);
        }
    }

    private void buildColumns() {
        columns.clear();
        for (int i = 0; i < COL_COUNT; i++) columns.add(new ArrayList<>());
        ModConfig c = ModConfig.get();

        // Combat и Movement — пока пустые
        // Render
        columns.get(2).add(new Feature("Entity Box", () -> c.entityBoxEnabled, v -> c.entityBoxEnabled = v, false));
        columns.get(2).add(new Feature("Full Bright", () -> c.fullBrightEnabled, v -> c.fullBrightEnabled = v, false));
        columns.get(2).add(new Feature("Interface", () -> c.interfaceEnabled, v -> c.interfaceEnabled = v, false));
        columns.get(2).add(new Feature("Item Physic", () -> c.itemPhysicsEnabled, v -> c.itemPhysicsEnabled = v, false));
        // Player
        columns.get(3).add(new Feature("Player Arrows", () -> c.arrowsEnabled, v -> c.arrowsEnabled = v, true));
        // Misc — пока пустой

        if (expandedColumn >= 0 && expandedColumn < COL_COUNT) {
            List<Feature> col = columns.get(expandedColumn);
            if (expandedFeature >= col.size()) {
                expandedFeature = -1;
                expandedColumn = -1;
            }
        } else {
            expandedFeature = -1;
            expandedColumn = -1;
        }
    }

    private List<Feature> visibleFeatures(int index) {
        List<Feature> src = columns.get(index);
        if (searchText.isEmpty()) return src;
        String q = searchText.toLowerCase();
        List<Feature> out = new ArrayList<>();
        for (Feature f : src) {
            if (f.label().toLowerCase().contains(q)) out.add(f);
        }
        return out;
    }

    private void layout() {
        int cw = MathHelper.clamp((this.width - 24 - COL_GAP * (COL_COUNT - 1)) / COL_COUNT, 80, 118);
        int total = cw * COL_COUNT + COL_GAP * (COL_COUNT - 1);
        int startX = (this.width - total) / 2;
        boolean searching = !searchText.isEmpty();

        for (int i = 0; i < COL_COUNT; i++) {
            int rows = visibleFeatures(i).size();
            colW[i] = cw;
            colX[i] = startX + i * (cw + COL_GAP);
            if (searching && rows == 0) {
                colH[i] = 0;
            } else {
                colH[i] = HEADER_H + Math.max(rows, 1) * ROW_H + 6;
            }
            int usable = this.height - 30;
            colY[i] = Math.max(6, (usable - colH[i]) / 2);
        }
    }

    private static boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ===== Отрисовка =====

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        layout();
        TextRenderer tr = this.textRenderer;

        for (int i = 0; i < COL_COUNT; i++) {
            if (colH[i] > 0) {
                drawColumn(context, tr, i, mouseX, mouseY);
            }
        }

        if (expandedColumn >= 0) {
            drawPopup(context, tr, mouseX, mouseY);
        }

        if (searchBox != null) {
            searchBox.render(context, mouseX, mouseY, delta);
            if (searchBox.getText().isEmpty() && !searchBox.isFocused()) {
                int bx = searchBox.getX() + 4;
                int by = searchBox.getY() + (searchBox.getHeight() - 8) / 2;
                context.drawText(tr, "Поиск по модулям", bx, by, COL_DIM, false);
            }
        }
    }

    private void drawColumn(DrawContext context, TextRenderer tr, int index, int mouseX, int mouseY) {
        int x = colX[index];
        int y = colY[index];
        int w = colW[index];
        int h = colH[index];

        fillRounded(context, x, y, w, h, COL_BG);
        drawFrame(context, x, y, w, h);

        context.drawText(tr, COLUMN_TITLES[index], x + 8, y + 7, COL_WHITE, true);
        context.fill(x, y + HEADER_H - 2, x + w, y + HEADER_H, 0xB0000000 | ACCENT);

        List<Feature> feats = visibleFeatures(index);
        if (feats.isEmpty()) {
            context.drawText(tr, "пусто", x + 8, y + HEADER_H + 4, COL_DIM, true);
            return;
        }

        for (int j = 0; j < feats.size(); j++) {
            Feature f = feats.get(j);
            int rowY = y + HEADER_H + 3 + j * ROW_H;
            if (inRect(mouseX, mouseY, x, rowY, w, ROW_H)) {
                context.fill(x, rowY, x + w, rowY + ROW_H, COL_HOVER);
            }

            boolean on = f.getter() != null && f.getter().getAsBoolean();
            context.drawText(tr, f.label(), x + 8, rowY + 5, on ? COL_WHITE : COL_DIM, true);

            if (f.hasSettings()) {
                context.drawText(tr, "\u2022\u2022\u2022", x + w - 40, rowY + 5, COL_DIM, true);
            }
            drawToggle(context, on, x + w - 6, rowY + 4, ACCENT);
        }
    }

    private void drawPopup(DrawContext context, TextRenderer tr, int mouseX, int mouseY) {
        ModConfig config = ModConfig.get();
        int pw = POPUP_W;
        int ph = POPUP_ARROWS_H;
        popupX = (this.width - pw) / 2;
        popupY = Math.max(6, (this.height - ph) / 2);
        int x = popupX + 10;
        int y = popupY;

        fillRounded(context, popupX, popupY, pw, ph, COL_BG);
        drawFrame(context, popupX, popupY, pw, ph);

        Feature f = columns.get(expandedColumn).get(expandedFeature);
        context.drawText(tr, f.label(), popupX + 10, popupY + 6, COL_WHITE, true);
        context.fill(popupX, popupY + HEADER_H - 4, popupX + pw, popupY + HEADER_H - 2, 0xB0000000 | ACCENT);

        drawSliderAt(context, tr, "Size", pct(config.arrowsSize), x, y + 16 + SIZE_Y,
                sliderT(config.arrowsSize, 0.5f, 3.0f), dragMode == DRAG_SIZE);
        drawSliderAt(context, tr, "Radius", pct(config.arrowsRadius), x, y + 16 + RADIUS_Y,
                sliderT(config.arrowsRadius, 0.4f, 1.5f), dragMode == DRAG_RADIUS);
    }

    private void drawSliderAt(DrawContext context, TextRenderer tr, String label, String value,
                              int x, int y, float t, boolean active) {
        context.drawText(tr, label, x, y, COL_GRAY, true);
        int vw = tr.getWidth(value);
        context.drawText(tr, value, popupX + POPUP_W - 10 - vw, y, active ? ACCENT_SOLID : COL_WHITE, true);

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
        switch (mode) {
            case DRAG_SIZE -> config.arrowsSize = snap(0.5f, 3.0f, 0.25f, t);
            case DRAG_RADIUS -> config.arrowsRadius = snap(0.4f, 1.5f, 0.1f, t);
            default -> { }
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x();
        int my = (int) click.y();
        int button = click.button();

        // Открытый попап настроек обрабатывается первым
        if (expandedColumn >= 0) {
            if (inRect(mx, my, popupX, popupY, POPUP_W, POPUP_ARROWS_H) && button == 0) {
                int y = popupY + 16;
                if (inRect(mx, my, popupX + 10, y + SIZE_Y - 2, trackW(), 24)) {
                    dragMode = DRAG_SIZE;
                    applySlider(DRAG_SIZE, mx);
                    return true;
                }
                if (inRect(mx, my, popupX + 10, y + RADIUS_Y - 2, trackW(), 24)) {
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

        boolean insideAnyColumn = false;
        for (int i = 0; i < COL_COUNT; i++) {
            if (colH[i] > 0 && inRect(mx, my, colX[i], colY[i], colW[i], colH[i])) {
                insideAnyColumn = true;
                break;
            }
        }

        // Клик по строке поиска — пусть его обрабатывает само поле через super
        if (searchBox != null
                && inRect(mx, my, searchBox.getX(), searchBox.getY(), searchBox.getWidth(), searchBox.getHeight())) {
            return super.mouseClicked(click, doubled);
        }

        if (!insideAnyColumn) {
            close();
            return true;
        }

        for (int i = 0; i < COL_COUNT; i++) {
            if (colH[i] == 0) continue;
            List<Feature> feats = visibleFeatures(i);
            for (int j = 0; j < feats.size(); j++) {
                Feature f = feats.get(j);
                int rowY = colY[i] + HEADER_H + 3 + j * ROW_H;
                if (!inRect(mx, my, colX[i], rowY, colW[i], ROW_H)) continue;

                // Клик по точкам настроек — раскрыть попап
                if (button == 0 && f.hasSettings() && mx >= colX[i] + colW[i] - 44 && mx < colX[i] + colW[i] - 30) {
                    expandedColumn = i;
                    expandedFeature = j;
                    return true;
                }
                // Остальная часть строки — вкл/выкл
                if (button == 0 && f.getter() != null) {
                    f.setter().set(!f.getter().getAsBoolean());
                    ModConfig.save();
                    return true;
                }
            }
        }

        return super.mouseClicked(click, doubled);
    }

    // Оба варианта сигнатур без @Override: совпадёт с версией игры тот, что существует,
    // второй останется обычным методом и сборке не помешает
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragMode != DRAG_NONE) {
            applySlider(dragMode, (int) click.x());
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragMode != DRAG_NONE) {
            applySlider(dragMode, (int) mouseX);
            return true;
        }
        return false;
    }

    public boolean mouseReleased(Click click) {
        if (dragMode != DRAG_NONE) {
            dragMode = DRAG_NONE;
            ModConfig.save();
            return true;
        }
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragMode != DRAG_NONE) {
            dragMode = DRAG_NONE;
            ModConfig.save();
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
