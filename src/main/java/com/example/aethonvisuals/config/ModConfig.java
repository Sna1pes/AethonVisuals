package com.example.aethonvisuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("aethonvisuals.json");

    private static ModConfig instance;

    // ===== Player Arrows (HUD) =====
    public boolean arrowsEnabled = true;
    public int arrowsColor = 0xFFFFFFFF;        // цвет стрелок, дефолт — белый
    public float arrowsSize = 1.0f;             // 0.5 .. 3.0 — размер стрелок
    public float arrowsRadius = 1.0f;           // 0.4 .. 1.5 — радиус кольца от прицела

    // ===== Render =====
    public boolean entityBoxEnabled = false;    // рамки вокруг сущностей
    public boolean fullBrightEnabled = false;   // полная яркость в темноте
    public boolean interfaceEnabled = false;    // прозрачные фоны интерфейса
    public boolean itemPhysicsEnabled = false;  // физичное поведение выпавших предметов

    public static ModConfig get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static void load() {
        try {
            if (Files.exists(PATH)) {
                instance = GSON.fromJson(Files.readString(PATH), ModConfig.class);
            }
        } catch (Exception e) {
            instance = null;
        }
        if (instance == null) {
            instance = new ModConfig();
            save();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(get()));
        } catch (IOException e) {
            // не даём сбою сохранения уронить игру
        }
    }
}
