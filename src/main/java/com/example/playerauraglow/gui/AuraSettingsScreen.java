package com.example.playerauraglow.gui;

import com.example.playerauraglow.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.awt.Color;

public class AuraSettingsScreen extends Screen {
    private boolean subMenuOpen = false;
    private ButtonWidget toggleButton;
    private StrengthSlider strengthSlider;

    // Параметры палитры HSB
    private float hue = 0.5f;
    private float saturation = 1.0f;
    private int paletteX, paletteY;
    private final int paletteWidth = 140;
    private final int paletteHeight = 80;
    private boolean draggingPalette = false;
    private boolean draggingHue = false;

    // Готовые цвета (Белый, Голубой, Фиолетовый, Золотой, Изумрудный)
    private static final int[] PRESET_COLORS = {
            0xFFFFFF, 0x00FFFF, 0xA020F0, 0xFFD700, 0x00FF7F
    };

    public AuraSettingsScreen() {
        super(Text.literal("Настройки подсветки игроков"));
        float[] hsb = Color.RGBtoHSB(
                (ModConfig.get().color >> 16) & 0xFF,
                (ModConfig.get().color >> 8) & 0xFF,
                ModConfig.get().color & 0xFF,
                null
        );
        this.hue = hsb[0];
        this.saturation = hsb[1];
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // Главная кнопка переключения (ЛКМ - вкл/выкл, ПКМ - открыть настройки)
        this.toggleButton = ButtonWidget.builder(getToggleText(), button -> {
            ModConfig.get().enabled = !ModConfig.get().enabled;
            button.setMessage(getToggleText());
            ModConfig.save();
        }).dimensions(centerX - 130, centerY - 80, 260, 20).build();
        this.addDrawableChild(this.toggleButton);

        // Координаты палитры
        this.paletteX = centerX - 80;
        this.paletteY = centerY - 45;

        // Слайдер силы свечения
        this.strengthSlider = new StrengthSlider(centerX - 80, paletteY + paletteHeight + 35, 160, 20, ModConfig.get().glowStrength);
        this.strengthSlider.visible = subMenuOpen;
        this.addDrawableChild(this.strengthSlider);
    }

    private Text getToggleText() {
        String state = ModConfig.get().enabled ? "§aВКЛ" : "§cВЫКЛ";
        return Text.literal("Подсветка воздуха рядом с игроками: " + state + " §7(ПКМ — настройки)");
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Обработка ПКМ по главной кнопке
        if (button == 1 && this.toggleButton.isMouseOver(mouseX, mouseY)) {
            this.subMenuOpen = !this.subMenuOpen;
            this.strengthSlider.visible = this.subMenuOpen;
            return true;
        }

        if (this.subMenuOpen && button == 0) {
            // Клик по основному полю палитры (Насыщенность / Яркость)
            if (mouseX >= paletteX && mouseX <= paletteX + paletteWidth &&
                mouseY >= paletteY && mouseY <= paletteY + paletteHeight) {
                this.draggingPalette = true;
                updateColorFromPalette(mouseX, mouseY);
                return true;
            }

            // Клик по полосе оттенка (Hue)
            int hueX = paletteX + paletteWidth + 6;
            if (mouseX >= hueX && mouseX <= hueX + 14 &&
                mouseY >= paletteY && mouseY <= paletteY + paletteHeight) {
                this.draggingHue = true;
                updateHue(mouseY);
                return true;
            }

            // Клик по готовым пресетам цветов
            int presetY = paletteY + paletteHeight + 8;
            for (int i = 0; i < PRESET_COLORS.length; i++) {
                int px = paletteX + i * 24;
                if (mouseX >= px && mouseX <= px + 18 && mouseY >= presetY && mouseY <= presetY + 18) {
                    setHexColor(PRESET_COLORS[i]);
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.subMenuOpen && button == 0) {
            if (this.draggingPalette) {
                updateColorFromPalette(mouseX, mouseY);
                return true;
            }
            if (this.draggingHue) {
                updateHue(mouseY);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.draggingPalette = false;
            this.draggingHue = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void updateColorFromPalette(double mouseX, double mouseY) {
        this.saturation = MathHelper.clamp((float) (mouseX - paletteX) / paletteWidth, 0.0f, 1.0f);
        float brightness = 1.0f - MathHelper.clamp((float) (mouseY - paletteY) / paletteHeight, 0.0f, 1.0f);
        int rgb = Color.HSBtoRGB(this.hue, this.saturation, Math.max(0.2f, brightness)) & 0xFFFFFF;
        ModConfig.get().color = rgb;
        ModConfig.save();
    }

    private void updateHue(double mouseY) {
        this.hue = MathHelper.clamp((float) (mouseY - paletteY) / paletteHeight, 0.0f, 1.0f);
        int rgb = Color.HSBtoRGB(this.hue, this.saturation, 1.0f) & 0xFFFFFF;
        ModConfig.get().color = rgb;
        ModConfig.save();
    }

    private void setHexColor(int hex) {
        ModConfig.get().color = hex;
        float[] hsb = Color.RGBtoHSB((hex >> 16) & 0xFF, (hex >> 8) & 0xFF, hex & 0xFF, null);
        this.hue = hsb[0];
        this.saturation = hsb[1];
        ModConfig.save();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 0xFFFFFF);

        if (this.subMenuOpen) {
            int panelLeft = paletteX - 10;
            int panelTop = paletteY - 18;
            int panelRight = paletteX + paletteWidth + 30;
            int panelBottom = paletteY + paletteHeight + 65;

            // Фон подменю
            context.fill(panelLeft, panelTop, panelRight, panelBottom, 0xB0101010);
            context.drawTextWithShadow(this.textRenderer, "Цвет свечения:", paletteX, paletteY - 12, 0xE0E0E0);

            // Отрисовка 2D-палитры
            for (int x = 0; x < paletteWidth; x += 2) {
                float s = (float) x / paletteWidth;
                int topCol = 0xFF000000 | (Color.HSBtoRGB(this.hue, s, 1.0f) & 0xFFFFFF);
                int botCol = 0xFF000000 | (Color.HSBtoRGB(this.hue, s, 0.2f) & 0xFFFFFF);
                context.fillGradient(paletteX + x, paletteY, paletteX + x + 2, paletteY + paletteHeight, topCol, botCol);
            }

            // Полоса выбора оттенка (Hue)
            int hueX = paletteX + paletteWidth + 6;
            for (int y = 0; y < paletteHeight; y += 2) {
                float h = (float) y / paletteHeight;
                int col = 0xFF000000 | (Color.HSBtoRGB(h, 1.0f, 1.0f) & 0xFFFFFF);
                context.fill(hueX, paletteY + y, hueX + 14, paletteY + y + 2, col);
            }

            // Пресеты готовых цветов
            int presetY = paletteY + paletteHeight + 8;
            for (int i = 0; i < PRESET_COLORS.length; i++) {
                int px = paletteX + i * 24;
                int col = 0xFF000000 | PRESET_COLORS[i];
                context.fill(px - 1, presetY - 1, px + 19, presetY + 19, 0xFF555555);
                context.fill(px, presetY, px + 18, presetY + 18, col);
            }

            // Превью текущего выбранного цвета
            int previewX = paletteX + paletteWidth + 6;
            context.fill(previewX - 1, presetY - 1, previewX + 15, presetY + 19, 0xFFFFFFFF);
            context.fill(previewX, presetY, previewX + 14, presetY + 18, 0xFF000000 | ModConfig.get().color);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static class StrengthSlider extends SliderWidget {
        public StrengthSlider(int x, int y, int width, int height, float currentVal) {
            super(x, y, width, height, Text.empty(), (currentVal - 0.1f) / 0.9f);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            int percent = (int) (ModConfig.get().glowStrength * 100);
            this.setMessage(Text.literal("Сила свечения: " + percent + "%"));
        }

        @Override
        protected void applyValue() {
            ModConfig.get().glowStrength = 0.1f + (float) this.value * 0.9f;
            ModConfig.save();
        }
    }
}
