package com.example.aethonvisuals.gui;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class AuraSettingsScreen extends Screen {
    private final Screen parent;
    private final ModConfig config;

    private int currentY;

    public AuraSettingsScreen() {
        this(null);
    }

    public AuraSettingsScreen(Screen parent) {
        super(Text.literal("AethonVisuals: настройки ореола"));
        this.parent = parent;
        this.config = ModConfig.get();
    }

    @Override
    protected void init() {
        currentY = 30;
        int x = this.width / 2 - 155;
        int sliderWidth = 310;

        // Включение мода
        addDrawableChild(CheckboxWidget.builder(Text.literal("Ореол включён"), this.textRenderer)
                .pos(x, currentY)
                .checked(config.enabled)
                .callback((checkbox, checked) -> {
                    config.enabled = checked;
                    ModConfig.save();
                })
                .build());
        currentY += 24;

        // Сила свечения
        addDrawableChild(new SliderWidget(x, currentY, sliderWidth, 20,
                Text.literal("Сила свечения: " + Math.round(config.glowStrength * 100) + "%"),
                (clamp(config.glowStrength, 0.1f, 1.0f) - 0.1f) / 0.9f) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Сила свечения: " + Math.round(config.glowStrength * 100) + "%"));
            }
            @Override
            protected void applyValue() {
                config.glowStrength = 0.1f + (float) (this.value * 0.9);
                ModConfig.save();
            }
        });
        currentY += 24;

        // Цвет: красный
        addDrawableChild(new SliderWidget(x, currentY, sliderWidth, 20,
                Text.literal("Цвет R: " + ((config.color >> 16) & 0xFF)),
                ((config.color >> 16) & 0xFF) / 255.0) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Цвет R: " + ((config.color >> 16) & 0xFF)));
            }
            @Override
            protected void applyValue() {
                int r = Math.round((float) (this.value * 255.0));
                config.color = (r << 16) | (config.color & 0x00FFFF);
                ModConfig.save();
            }
        });
        currentY += 24;

        // Цвет: зелёный
        addDrawableChild(new SliderWidget(x, currentY, sliderWidth, 20,
                Text.literal("Цвет G: " + ((config.color >> 8) & 0xFF)),
                ((config.color >> 8) & 0xFF) / 255.0) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Цвет G: " + ((config.color >> 8) & 0xFF)));
            }
            @Override
            protected void applyValue() {
                int g = Math.round((float) (this.value * 255.0));
                config.color = (config.color & 0xFF00FF) | (g << 8);
                ModConfig.save();
            }
        });
        currentY += 24;

        // Цвет: синий
        addDrawableChild(new SliderWidget(x, currentY, sliderWidth, 20,
                Text.literal("Цвет B: " + (config.color & 0xFF)),
                (config.color & 0xFF) / 255.0) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Цвет B: " + (config.color & 0xFF)));
            }
            @Override
            protected void applyValue() {
                int b = Math.round((float) (this.value * 255.0));
                config.color = (config.color & 0xFFFF00) | b;
                ModConfig.save();
            }
        });
        currentY += 26;

        // Пульсация при низком HP
        addDrawableChild(CheckboxWidget.builder(Text.literal("Пульсация при низком HP"), this.textRenderer)
                .pos(x, currentY)
                .checked(config.pulseEnabled)
                .callback((checkbox, checked) -> {
                    config.pulseEnabled = checked;
                    ModConfig.save();
                })
                .build());
        currentY += 24;

        // Скорость пульса
        addDrawableChild(new SliderWidget(x, currentY, sliderWidth, 20,
                Text.literal("Скорость пульса: " + String.format("%.1f", config.pulseSpeed)),
                (clamp(config.pulseSpeed, 0.5f, 10.0f) - 0.5f) / 9.5f) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Скорость пульса: " + String.format("%.1f", config.pulseSpeed)));
            }
            @Override
            protected void applyValue() {
                config.pulseSpeed = 0.5f + (float) (this.value * 9.5);
                ModConfig.save();
            }
        });
        currentY += 24;

        // Порог HP
        addDrawableChild(new SliderWidget(x, currentY, sliderWidth, 20,
                Text.literal("Порог HP: " + Math.round(config.lowHealthThreshold * 100) + "%"),
                clamp(config.lowHealthThreshold, 0.05f, 0.95f)) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Порог HP: " + Math.round(config.lowHealthThreshold * 100) + "%"));
            }
            @Override
            protected void applyValue() {
                config.lowHealthThreshold = 0.05f + (float) (this.value * 0.90);
                ModConfig.save();
            }
        });
        currentY += 24;

        // Лимит игроков
        addDrawableChild(new SliderWidget(x, currentY, sliderWidth, 20,
                Text.literal("Лимит игроков: " + config.maxVisiblePlayers),
                clamp(config.maxVisiblePlayers, 0, 50) / 50.0) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Лимит игроков: " + config.maxVisiblePlayers));
            }
            @Override
            protected void applyValue() {
                config.maxVisiblePlayers = Math.round((float) (this.value * 50.0));
                ModConfig.save();
            }
        });
        currentY += 30;

        // Кнопка «Готово»
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), button -> close())
                .dimensions(this.width / 2 - 100, this.height - 30, 200, 20)
                .build());
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);
    }

    @Override
    public void close() {
        ModConfig.save();
        if (parent != null) {
            this.client.setScreen(parent);
        } else {
            this.client.setScreen(null);
        }
    }
}
