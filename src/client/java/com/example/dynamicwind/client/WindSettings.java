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
    boolean mapFlow = true, mapReadings = true, mapContours = true, mapColors = true;
    boolean groundStreaks = true, highways = true, spirals = true;
    int dustDevils = 100, cape = 100, banner = 100, lantern = 100, sign = 100, web = 100;
    int crops = 100, grass = 100, vines = 100, waves = 100;
    int flightVolume = 100;
    private transient volatile com.example.dynamicwind.Wind air = com.example.dynamicwind.Wind.CALM;

    void sampleTerrain(net.minecraft.client.Minecraft client) {
        var entity = client.getCameraEntity();
        air = entity == null || client.level == null ? com.example.dynamicwind.Wind.CALM
            : com.example.dynamicwind.WindField.forecast(client.level, entity.blockPosition(), 0);
    }

    public void writeTerrain(com.mojang.blaze3d.buffers.Std140Builder data) {
        var wind = air;
        data.putVec2((float) wind.x(), (float) wind.z())
            .putVec4(strength(crops), strength(vines), strength(grass), strength(waves))
            .putVec4(strength(lantern), strength(web), 0, 0);
    }

    private static float strength(int percent) { return Math.clamp(percent, 0, 200) / 100f; }
    public static double signSwing() { return strength(INSTANCE.sign); }
    public static double bannerSwing() { return strength(INSTANCE.banner); }
    public static double capeSwing() { return strength(INSTANCE.cape); }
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
                    settings.dustDevils = Math.clamp(settings.dustDevils, 0, 200);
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
