package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.awt.Color;

public class AuraSettingsScreen extends Screen {
    private boolean subMenuOpen = false;
    private ButtonWidget toggleButton;
    private ButtonWidget openSettingsButton;
    private HueSlider hueSlider;
    private SatSlider satSlider;
    private StrengthSlider strengthSlider;
    private final ButtonWidget[] presetButtons = new ButtonWidget[5];

    private float hue = 0.5f;
    private float saturation = 1.0f;

    private static final int[] PRESET_COLORS = {
            0xFFFFFF, 0x00FFFF, 0xA020F0, 0xFFD700, 0x00FF7F
    };
    private static final String[] PRESET_NAMES = {
            "Белый", "Голубой", "Фиол.", "Золотой", "Изумр."
    };

    public AuraSettingsScreen() {
        super(Text.literal("AethonVisuals"));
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

        // Главная кнопка переключения (ВКЛ / ВЫКЛ)
        this.toggleButton = ButtonWidget.builder(getToggleText(), button -> {
            ModConfig.get().enabled = !ModConfig.get().enabled;
            button.setMessage(getToggleText());
            ModConfig.save();
        }).dimensions(centerX - 130, centerY - 85, 195, 20).build();
        this.addDrawableChild(this.toggleButton);

        // Кнопка открытия настроек цвета и яркости
        this.openSettingsButton = ButtonWidget.builder(Text.literal("Настройки ⚙"), button -> {
            this.subMenuOpen = !this.subMenuOpen;
            updateSubMenuVisibility();
        }).dimensions(centerX + 68, centerY - 85, 62, 20).build();
        this.addDrawableChild(this.openSettingsButton);

        int startY = centerY - 45;

        // Слайдер оттенка (любой цвет из спектра)
        this.hueSlider = new HueSlider(centerX - 130, startY, 260, 20, this.hue);
        this.addDrawableChild(this.hueSlider);

        // Слайдер насыщенности цвета
        this.satSlider = new SatSlider(centerX - 130, startY + 24, 260, 20, this.saturation);
        this.addDrawableChild(this.satSlider);

        // 5 готовых пресетов цвета
        for (int i = 0; i < PRESET_COLORS.length; i++) {
            final int hex = PRESET_COLORS[i];
            int bx = centerX - 130 + (i * 53);
            this.presetButtons[i] = ButtonWidget.builder(
                    Text.literal(PRESET_NAMES[i]).styled(s -> s.withColor(hex)),
                    b -> setHexColor(hex)
            ).dimensions(bx, startY + 50, 50, 18).build();
            this.addDrawableChild(this.presetButtons[i]);
        }

        // Слайдер силы свечения (яркости)
        this.strengthSlider = new StrengthSlider(centerX - 130, startY + 74, 260, 20, ModConfig.get().glowStrength);
        this.addDrawableChild(this.strengthSlider);

        updateSubMenuVisibility();
    }

    private void updateSubMenuVisibility() {
        this.hueSlider.visible = subMenuOpen;
        this.satSlider.visible = subMenuOpen;
        this.strengthSlider.visible = subMenuOpen;
        for (ButtonWidget btn : presetButtons) {
            if (btn != null) btn.visible = subMenuOpen;
        }
    }

    private Text getToggleText() {
        String state = ModConfig.get().enabled ? "§aВКЛ" : "§cВЫКЛ";
        return Text.literal("Подсветка воздуха: " + state);
    }

    private void updateColor() {
        ModConfig.get().color = Color.HSBtoRGB(this.hue, this.saturation, 1.0f) & 0xFFFFFF;
        ModConfig.save();
    }

    private void setHexColor(int hex) {
        ModConfig.get().color = hex;
        float[] hsb = Color.RGBtoHSB((hex >> 16) & 0xFF, (hex >> 8) & 0xFF, hex & 0xFF, null);
        this.hue = hsb[0];
        this.saturation = hsb[1];
        ModConfig.save();
        this.clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 18, 0xFFFFFF);

        if (this.subMenuOpen) {
            int centerX = this.width / 2;
            int startY = this.height / 2 - 45;
            // Полоса предпросмотра выбранного цвета над настройками
            context.fill(centerX - 130, startY - 10, centerX + 130, startY - 4, 0xFF000000 | ModConfig.get().color);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private class HueSlider extends SliderWidget {
        public HueSlider(int x, int y, int width, int height, float currentVal) {
            super(x, y, width, height, Text.empty(), currentVal);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            int deg = (int) (this.value * 360);
            this.setMessage(Text.literal("Оттенок цвета: " + deg + "°"));
        }

        @Override
        protected void applyValue() {
            hue = (float) this.value;
            updateColor();
        }
    }

    private class SatSlider extends SliderWidget {
        public SatSlider(int x, int y, int width, int height, float currentVal) {
            super(x, y, width, height, Text.empty(), currentVal);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            int pct = (int) (this.value * 100);
            this.setMessage(Text.literal("Насыщенность цвета: " + pct + "%"));
        }

        @Override
        protected void applyValue() {
            saturation = (float) this.value;
            updateColor();
        }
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
