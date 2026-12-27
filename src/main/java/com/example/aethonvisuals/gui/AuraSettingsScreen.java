package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.Click;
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
    private ButtonWidget openSettingsButton;
    private HueSlider hueSlider;
    private SatSlider satSlider;
    private StrengthSlider strengthSlider;
    private final ButtonWidget[] presetButtons = new ButtonWidget[5];

    private float hue = 0.5f;
    // Насыщенность в единицах 0..2.0 (1.0 = 100%)
    private float saturation = 1.0f;

    private static final int[] PRESET_COLORS = {
            0xFFFFFF, 0x00FFFF, 0xA020F0, 0xFFD700, 0x00FF7F
    };
    private static final String[] PRESET_NAMES = {
            "Белый", "Голубой", "Фиол.", "Золотой", "Изумр."
    };

    public AuraSettingsScreen() {
        super(Text.literal("AethonVisuals"));
        int color = ModConfig.get().color;
        float[] hsb = Color.RGBtoHSB(
                (color >> 16) & 0xFF,
                (color >> 8) & 0xFF,
                color & 0xFF,
                null
        );
        this.hue = hsb[0];
        this.saturation = ModConfig.get().saturation;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // Главная кнопка переключения (ВКЛ / ВЫКЛ).
        // ПКМ по ней открывает вложенную панель настроек (см. mouseClicked).
        this.toggleButton = ButtonWidget.builder(getToggleText(), button -> {
            ModConfig.get().enabled = !ModConfig.get().enabled;
            button.setMessage(getToggleText());
            ModConfig.save();
        }).dimensions(centerX - 130, centerY - 85, 195, 20).build();
        this.addDrawableChild(this.toggleButton);

        // Кнопка дублирует ПКМ для тех, кто не знает про правый клик
        this.openSettingsButton = ButtonWidget.builder(Text.literal("Настройки ⚙"), button -> {
            this.subMenuOpen = !this.subMenuOpen;
            updateSubMenuVisibility();
        }).dimensions(centerX + 68, centerY - 85, 62, 20).build();
        this.addDrawableChild(this.openSettingsButton);

        int startY = centerY - 45;

        this.hueSlider = new HueSlider(centerX - 130, startY, 260, 20, this.hue);
        this.addDrawableChild(this.hueSlider);

        this.satSlider = new SatSlider(centerX - 130, startY + 24, 260, 20, this.saturation);
        this.addDrawableChild(this.satSlider);

        for (int i = 0; i < PRESET_COLORS.length; i++) {
            final int hex = PRESET_COLORS[i];
            int bx = centerX - 130 + (i * 52);
            this.presetButtons[i] = ButtonWidget.builder(
                    Text.literal(PRESET_NAMES[i]).styled(s -> s.withColor(hex)),
                    b -> setHexColor(hex)
            ).dimensions(bx, startY + 50, 49, 18).build();
            this.addDrawableChild(this.presetButtons[i]);
        }

        this.strengthSlider = new StrengthSlider(centerX - 130, startY + 74, 260, 20, ModConfig.get().glowStrength);
        this.addDrawableChild(this.strengthSlider);

        updateSubMenuVisibility();
    }

    // В Yarn 1.21.9+ метод принимает Click и флаг двойного клика
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int button = click.button();
        if (button == 1 && isOverToggle(click.x(), click.y())) {
            this.subMenuOpen = !this.subMenuOpen;
            updateSubMenuVisibility();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    private boolean isOverToggle(double mouseX, double mouseY) {
        return mouseX >= toggleButton.getX()
                && mouseX < toggleButton.getX() + toggleButton.getWidth()
                && mouseY >= toggleButton.getY()
                && mouseY < toggleButton.getY() + toggleButton.getHeight();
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
        // До 100% — обычный HSB
        int rgb = Color.HSBtoRGB(this.hue, Math.min(this.saturation, 1.0f), 1.0f) & 0xFFFFFF;
        // Выше 100% — перенасыщение: расталкиваем каналы от среднего
        if (this.saturation > 1.0f) {
            rgb = oversaturate(rgb, this.saturation - 1.0f);
        }
        ModConfig.get().color = rgb;
    }

    private static int oversaturate(int rgb, float k) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        float avg = (r + g + b) / 3f;
        float f = 1f + k;
        r = MathHelper.clamp((int) ((r - avg) * f + avg), 0, 255);
        g = MathHelper.clamp((int) ((g - avg) * f + avg), 0, 255);
        b = MathHelper.clamp((int) ((b - avg) * f + avg), 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    private void setHexColor(int hex) {
        ModConfig.get().color = hex;
        float[] hsb = Color.RGBtoHSB((hex >> 16) & 0xFF, (hex >> 8) & 0xFF, hex & 0xFF, null);
        this.hue = hsb[0];
        this.saturation = Math.min(hsb[1], 1.0f);
        ModConfig.get().saturation = this.saturation;
        updateColor();
        this.clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 18, 0xFFFFFF);

        if (this.subMenuOpen) {
            int centerX = this.width / 2;
            int startY = this.height / 2 - 45;
            context.fill(centerX - 130, startY - 10, centerX + 130, startY - 4, 0xFF000000 | ModConfig.get().color);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        // Сохраняем конфиг один раз при закрытии экрана
        ModConfig.save();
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
        public SatSlider(int x, int y, int width, int height, float currentSat) {
            // Слайдер всегда 0..1, насыщенность храним как 0..2.0
            super(x, y, width, height, Text.empty(), currentSat / 2.0f);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            int pct = (int) (saturation * 100);
            this.setMessage(Text.literal("Насыщенность цвета: " + pct + "%"));
        }

        @Override
        protected void applyValue() {
            saturation = (float) this.value * 2.0f;
            ModConfig.get().saturation = saturation;
            updateColor();
        }
    }

    private class StrengthSlider extends SliderWidget {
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
        }
    }
}
