package com.example.dynamicwind.client;

import com.example.dynamicwind.MustVeBeenTheWind;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class WindSettings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
        .resolve("mustve-been-the-wind.json");
    static final int MAX_RADIUS = 8;
    public static final WindSettings INSTANCE = load();

    boolean hud;
    boolean speedometer = true;
    boolean windSounds = true;
    int ambientVolume = 65, mountainVolume = 80, forestVolume = 70, stormVolume = 85, indoorVolume = 18;
    int leafInfluence = 100, flowerPetals = 100, litterSwirls = 100, sandSwirls = 100;
    boolean arrows;
    boolean sound = true;
    boolean streaks = true;
    public boolean testCape;
    int radius = 3;

    private static WindSettings load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                WindSettings settings = JSON.fromJson(reader, WindSettings.class);
                if (settings != null) {
                    settings.radius = Math.clamp(settings.radius, 1, MAX_RADIUS);
                    settings.leafInfluence = Math.clamp(settings.leafInfluence, 0, 100);
                    settings.flowerPetals = Math.clamp(settings.flowerPetals, 0, 200);
                    settings.litterSwirls = Math.clamp(settings.litterSwirls, 0, 200);
                    settings.sandSwirls = Math.clamp(settings.sandSwirls, 0, 200);
                    return settings;
                }
            } catch (IOException | JsonParseException e) {
                MustVeBeenTheWind.LOGGER.warn("Could not read wind settings", e);
            }
        }
        return new WindSettings();
    }

    void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, JSON.toJson(this));
        } catch (IOException e) {
            MustVeBeenTheWind.LOGGER.warn("Could not save wind settings", e);
        }
    }
}
