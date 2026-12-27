package com.example.aethonvisuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aethonvisuals.json");
    private static ModConfig instance = new ModConfig();

    // Player Arrows
    public boolean arrowsEnabled = true;
    public float arrowsSize = 1.0f;
    public float arrowsRadius = 1.0f;
    public int arrowsColor = 0xFF55FFFF;

    // Render
    public boolean chinaHatEnabled = false;
    public int chinaHatColor = 0xFFFF5555;
    public boolean entityBoxEnabled = false;
    public boolean fullBrightEnabled = false;
    public boolean itemPhysicsEnabled = false;
    public boolean interfaceEnabled = false;

    // Movement
    public boolean noDelayEnabled = false;

    public static ModConfig get() {
        return instance;
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                ModConfig loaded = GSON.fromJson(Files.readString(FILE), ModConfig.class);
                if (loaded != null) instance = loaded;
            }
        } catch (Exception ignored) {
        }
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException ignored) {
        }
    }
}
