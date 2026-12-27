package com.example.aethonvisuals.gui;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AethonMenuScreen extends Screen {

    // Отладочный маркер: красная полоска сверху и надпись AETHON.
    // Если они видны в игре - render() вызывается.
    private static final int MARKER_COLOR = 0xFFFF2020;

    private static final int BG            = 0xE0101010;
    private static final int PANEL         = 0xE01A1A22;
    private static final int PANEL_DARK = 0xE0121218;
    private static final int BORDER        = 0xFF3A3A4A;
    private static final int ACCENT        = 0xFF3AA0FF;
    private static final int TEXT          = 0xFFE8E8F0;
    private static final int TEXT_DIM      = 0xFF9090A0;
    private static final int ROW_HOVER     = 0xFF2A2A3A;
    private static final int GREEN         = 0xFF3ADF6E;

    private record Module(String category, String name, String description) {}

    private static final List<Module> MODULES = new ArrayList<>();
    static {
        String c = "Combat";
        MODULES.add(new Module(c, "KillAura", "Атакует игроков рядом с вами"));
        MODULES.add(new Module(c, "Velocity", "Снижает отбрасывание"));
        MODULES.add(new Module(c, "AutoClicker", "Автоматические клики"));
        MODULES.add(new Module(c, "Criticals", "Критические удары"));
        c = "Movement";
        MODULES.add(new Module(c, "Speed", "Ускоряет передвижение"));
        MODULES.add(new Module(c, "NoDelay", "Убирает задержку действий"));
        MODULES.add(new Module(c, "Sprint", "Автобег"));
        MODULES.add(new Module(c, "Step", "Подъём по блокам без прыжка"));
        MODULES.add(new Module(c, "Flight", "Полёт"));
        c = "Render";
        MODULES.add(new Module(c, "EntityBox", "Обводка сущностей"));
        MODULES.add(new Module(c, "FullBright", "Яркость на максимум"));
        MODULES.add(new Module(c, "ItemPhysics", "Физика предметов"));
        MODULES.add(new Module(c, "ChinaHat", "Шляпа над игроком"));
        MODULES.add(new Module(c, "HudArrows", "Стрелки на игроках"));
        MODULES.add(new Module(c, "Aura", "Аура вокруг игрока"));
        c = "Player";
        MODULES.add(new Module(c, "NoFall", "Отключает урон от падения"));
        MODULES.add(new Module(c, "FastPlace", "Быстрая установка блоков"));
        MODULES.add(new Module(c, "AntiHunger", "Меньше тратится голод"));
        MODULES.add(new Module(c, "AutoRespawn", "Мгновенный респавн"));
        c = "Misc";
        MODULES.add(new Module(c, "AntiAFK", "Не отключаться за АФК"));
        MODULES.add(new Module(c, "AutoTool", "Сам выбирает инструмент"));
        MODULES.add(new Module(c, "ChestStealer", "Быстро забирает сундуки"));
        MODULES.add(new Module(c, "Timer", "Ускорение тиков"));
    }

    private final Map<String, Boolean> enabled = new HashMap<>();
    private final Map<String, Double> values = new HashMap<>();
    private final Map<String, Integer> rowX = new HashMap<>();
    private final Map<String, Integer> rowY = new HashMap<>();
    private final Map<String, Integer> rowW = new HashMap<>();

    private Module selected = null;
    private String query = "";
    private boolean renderLogged = false;

    // Геометрия для кликов
    private int delX, delY;          // кнопка удаления символа поиска
    private boolean searchDelVisible = false;

    // Панель настроек
    private int sPanelX, sPanelY, sPanelW = 170, sPanelH = 150;
    private int toggleX, toggleY;
    private int sliderX, sliderY, sliderW;
    private int closeX, closeY;
    private boolean sliderArmed = false;
    private boolean sliderHot = false;

    public AethonMenuScreen() {
        super(Text.literal("AethonVisuals"));
        System.out.println("[AETHON] Screen created");
        for (Module m : MODULES) {
            enabled.putIfAbsent(m.name(), false);
            values.putIfAbsent(m.name(), 50.0);
        }
    }

    @Override
    protected void init() {
        super.init();
        System.out.println("[AETHON] init called");
    }

    private List<Module> visibleModules(String category) {
        List<Module> out = new ArrayList<>();
        String q = query.toLowerCase();
        for (Module m : MODULES) {
            if (!m.category().equals(category)) continue;
            if (!q.isEmpty() && !m.name().toLowerCase().contains(q)) continue;
            out.add(m);
        }
        return out;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (!renderLogged) {
            System.out.println("[AETHON] render called");
            renderLogged = true;
        }
        // фон-затемнение
        context.fill(0, 0, this.width, this.height, BG);

        // отладочный маркер
        context.fill(0, 0, this.width, 4, MARKER_COLOR);
        context.drawText(this.textRenderer, "AETHON", 8, 8, 0xFFFFFF40, true);

        // строка поиска
        int searchW = Math.min(240, this.width - 20);
        context.fill(this.width - searchW - 10, 6, this.width - 10, 24, PANEL_DARK);
        context.drawBorder(this.width - searchW - 10, 6, searchW, 18, query.isEmpty() ? BORDER : ACCENT);
        String shown = "Search: " + query + "_";
        context.drawText(this.textRenderer, shown, this.width - searchW - 6, 11, TEXT, false);
        if (!query.isEmpty()) {
            delX = this.width - 22;
            delY = 8;
            searchDelVisible = true;
            context.fill(delX, delY, delX + 12, delY + 12, 0x40FFFFFF);
            context.drawText(this.textRenderer, "x", delX + 4, delY + 2, TEXT, false);
        } else {
            searchDelVisible = false;
        }

        // пять колонок
        String[] cats = {"Combat", "Movement", "Render", "Player", "Misc"};
        int margin = 10, gap = 6;
        int colW = (this.width - margin * 2 - gap * (cats.length - 1)) / cats.length;
        int top = 30;

        for (int i = 0; i < cats.length; i++) {
            int x = margin + i * (colW + gap);
            int y = top;

            // шапка категории
            context.fill(x, y, x + colW, y + 18, PANEL);
            context.drawBorder(x, y, colW, 18, BORDER);
            String head = cats[i];
            int hw = this.textRenderer.getWidth(head);
            context.drawText(this.textRenderer, head, x + (colW - hw) / 2, y + 5, ACCENT, true);
            y += 22;

            List<Module> mods = visibleModules(cats[i]);
            if (mods.isEmpty()) {
                String none = query.isEmpty() ? "-" : "нет";
                context.drawText(this.textRenderer, none, x + 6, y + 6, TEXT_DIM, false);
                y += 20;
            }
            for (Module m : mods) {
                boolean on = Boolean.TRUE.equals(enabled.get(m.name()));
                boolean hover = mouseX >= x && mouseX < x + colW && mouseY >= y && mouseY < y + 20;
                context.fill(x, y, x + colW, y + 20, hover ? ROW_HOVER : PANEL);
                context.drawBorder(x, y, colW, 20, selected == m ? ACCENT : BORDER);

                // индикатор включения
                context.fill(x + 4, y + 7, x + 9, y + 12, on ? GREEN : 0xFF555560);
                String label = m.name();
                int maxW = colW - 22;
                String drawLabel = label;
                while (this.textRenderer.getWidth(drawLabel) > maxW && drawLabel.length() > 1) {
                    drawLabel = drawLabel.substring(0, drawLabel.length() - 1);
                }
                context.drawText(this.textRenderer, drawLabel, x + 14, y + 6, on ? GREEN : TEXT, false);

                rowX.put(m.name(), x);
                rowY.put(m.name(), y);
                rowW.put(m.name(), colW);
                y += 22;
            }
        }

        // панель настроек справа
        if (selected != null) {
            renderSettings(context, mouseX, mouseY);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderSettings(DrawContext context, int mouseX, int mouseY) {
        sPanelW = 170;
        sPanelX = this.width - sPanelW - 10;
        sPanelY = 60;
        sPanelH = 130;

        context.fill(sPanelX, sPanelY, sPanelX + sPanelW, sPanelY + sPanelH, PANEL);
        context.drawBorder(sPanelX, sPanelY, sPanelW, sPanelH, ACCENT);

        // заголовок панели
        String head = selected.name();
        context.drawText(this.textRenderer, head, sPanelX + 8, sPanelY + 6, TEXT, true);

        // закрыть
        closeX = sPanelX + sPanelW - 16;
        closeY = sPanelY + 4;
        boolean hoverX = mouseX >= closeX && mouseX < closeX + 12 && mouseY >= closeY && mouseY < closeY + 12;
        context.fill(closeX, closeY, closeX + 12, closeY + 12, hoverX ? 0xFFCC3030 : 0xFF333340);
        context.drawText(this.textRenderer, "x", closeX + 4, closeY + 2, TEXT, false);

        // описание
        List<String> lines = wrap(selected.description(), sPanelW - 16);
        int ly = sPanelY + 20;
        for (String s : lines) {
            context.drawText(this.textRenderer, s, sPanelX + 8, ly, TEXT_DIM, false);
            ly += 10;
        }

        // переключатель
        boolean on = Boolean.TRUE.equals(enabled.get(selected.name()));
        toggleX = sPanelX + 8;
        toggleY = ly + 4;
        String t = "Enabled: " + (on ? "ON" : "OFF");
        boolean hoverT = mouseX >= toggleX && mouseX < toggleX + 90 && mouseY >= toggleY && mouseY < toggleY + 14;
        if (hoverT) context.fill(toggleX - 2, toggleY - 1, toggleX + 92, toggleY + 13, ROW_HOVER);
        context.drawText(this.textRenderer, t, toggleX, toggleY, on ? GREEN : TEXT, false);

        // слайдер: клик по половинам меняет значение на 10
        sliderX = sPanelX + 8;
        sliderY = toggleY + 22;
        sliderW = sPanelW - 16;
        context.drawText(this.textRenderer, "Value: " + String.format(java.util.Locale.ROOT, "%.0f", values.get(selected.name())), sliderX, sliderY, TEXT, false);
        sliderY += 12;
        context.fill(sliderX, sliderY, sliderX + sliderW, sliderY + 6, 0xFF333340);
        double frac = values.get(selected.name()) / 100.0;
        int fillW = (int) (sliderW * frac);
        context.fill(sliderX, sliderY, sliderX + fillW, sliderY + 6, ACCENT);
        sliderHot = mouseX >= sliderX && mouseX <= sliderX + sliderW && mouseY >= sliderY && mouseY < sliderY + 8;
    }

    private List<String> wrap(String text, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            if (this.textRenderer.getWidth(cur + (cur.length() > 0 ? " " : "") + word) > maxW) {
                if (cur.length() > 0) out.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                if (cur.length() > 0) cur.append(" ");
                cur.append(word);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mouseX = click.x();
        int mouseY = click.y();
        int button = click.button();

        // кнопка очистки поиска
        if (searchDelVisible && mouseX >= delX && mouseX < delX + 12 && mouseY >= delY && mouseY < delY + 12) {
            query = query.substring(0, Math.max(0, query.length() - 1));
            return true;
        }

        // строки модулей: ЛКМ - вкл/выкл, ПКМ - настройки
        for (Module m : MODULES) {
            Integer rx = rowX.get(m.name());
            Integer ry = rowY.get(m.name());
            Integer rw = rowW.get(m.name());
            if (rx == null || ry == null || rw == null) continue;
            if (mouseX >= rx && mouseX < rx + rw && mouseY >= ry && mouseY < ry + 20) {
                if (button == 0) {
                    enabled.put(m.name(), !Boolean.TRUE.equals(enabled.get(m.name())));
                } else if (button == 1) {
                    selected = (selected == m) ? null : m;
                }
                return true;
            }
        }

        // панель настроек
        if (selected != null) {
            if (mouseX >= closeX && mouseX < closeX + 12 && mouseY >= closeY && mouseY < closeY + 12) {
                selected = null;
                return true;
            }
            if (mouseX >= toggleX && mouseX < toggleX + 92 && mouseY >= toggleY && mouseY < toggleY + 14) {
                enabled.put(selected.name(), !Boolean.TRUE.equals(enabled.get(selected.name())));
                return true;
            }
            if (sliderHot) {
                double v = values.get(selected.name());
                boolean left = mouseX < sliderX + sliderW / 2;
                values.put(selected.name(), Math.max(0.0, Math.min(100.0, v + (left ? -10 : 10))));
                return true;
            }
            if (mouseX < sPanelX || mouseX > sPanelX + sPanelW || mouseY < sPanelY || mouseY > sPanelY + sPanelH) {
                selected = null;
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (input.isValidChar()) {
            query += input.asString();
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
