package com.example.aethonvisuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("aethonvisuals.json");

    private static ModConfig instance;

    // Основные настройки
    public boolean enabled = true;
    public int color = 0xFF5555;                 // цвет ореола (RGB)
    public float glowStrength = 0.65f;           // сила свечения (0.1–1.0)

    // Пульсация при низком HP
    public boolean pulseEnabled = true;          // пульсация при низком HP
    public float pulseSpeed = 2.0f;              // скорость пульса (0.5–10.0)
    public float lowHealthThreshold = 0.2f;      // порог: доля здоровья (0.2 = 20%)

    // Лимит подсвечиваемых игроков
    public int maxVisiblePlayers = 10;           // сколько игроков подсвечивать максимум (0 = без лимита)

    public static ModConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static ModConfig load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                String json = Files.readString(CONFIG_PATH);
                ModConfig loaded = GSON.fromJson(json, ModConfig.class);
                if (loaded != null) {
                    return loaded;
                }
            }
        } catch (Exception e) {
            System.err.println("[AethonVisuals] Не удалось загрузить конфиг, использую значения по умолчанию: " + e.getMessage());
        }
        return new ModConfig();
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(get()));
        } catch (Exception e) {
            System.err.println("[AethonVisuals] Не удалось сохранить конфиг: " + e.getMessage());
        }
    }
}
