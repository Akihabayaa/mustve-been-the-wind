package com.example.dynamicwind.client;

import com.example.dynamicwind.MustVeBeenTheWind;
import com.example.dynamicwind.FieldMotion;
import com.example.dynamicwind.WindField;
import net.minecraft.client.Minecraft;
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
    int dustDevils = 100, cape = 100, banner = 100, lantern = 100, sign = 100;
    int crops = 100, grass = 100, vines = 100, waves = 100;
    int flightVolume = 100;
    private transient volatile FieldMotion motion;

    void sampleTerrain(Minecraft client) {
        var entity = client.getCameraEntity();
        if (entity == null || client.level == null) {
            motion = null;
            return;
        }
        if (client.isPaused()) return;
        var pos = entity.blockPosition();
        motion = FieldMotion.advance(motion, pos.getX(), pos.getZ(), client.level.getGameTime(),
            WindField.forecast(client.level, pos, 0));
    }

    public void writeTerrain(com.mojang.blaze3d.buffers.Std140Builder data) {
        writeTerrain(data, false);
    }

    public void writeTerrain(com.mojang.blaze3d.buffers.Std140Builder data, boolean sodium) {
        var client = Minecraft.getInstance();
        var eye = client.gameRenderer.mainCamera().position();
        int x = sodium ? (int) eye.x : (int) Math.floor(eye.x);
        int y = sodium ? (int) eye.y : (int) Math.floor(eye.y);
        int z = sodium ? (int) eye.z : (int) Math.floor(eye.z);
        var frame = motion;
        if (frame == null) frame = FieldMotion.CALM;
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double angle = frame.angle(partial);
        double speed = frame.speed(partial);
        data.putVec2((float) (Math.cos(angle) * speed), (float) (Math.sin(angle) * speed))
            .putVec4(strength(crops), strength(vines), strength(grass), strength(waves))
            .putVec4(strength(lantern), (float) frame.phaseAt(x, z, partial),
                (float) ((frame.tick() % 24000 + partial) * Math.TAU / 24000), 0)
            .putVec4((float) ((0.81 * x + 0.37 * z) % Math.TAU),
                (float) ((0.13 * x + 0.17 * z) % Math.TAU),
                (float) ((1.61 * x + 0.69 * y + 1.28 * z) % Math.TAU), 0);
    }

    // Iris packs work in camera-relative coordinates. Carry the phase to the exact eye position.
    public org.joml.Vector4f packWind() {
        var client = Minecraft.getInstance();
        var eye = client.gameRenderer.mainCamera().position();
        var frame = motion;
        if (frame == null) frame = FieldMotion.CALM;
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double angle = frame.angle(partial), speed = frame.speed(partial) * 10;
        return new org.joml.Vector4f((float) (Math.cos(angle) * speed), (float) (Math.sin(angle) * speed),
            (float) frame.phaseAt(eye.x, eye.z, partial), strength(lantern));
    }

    public org.joml.Vector4f packPlants() {
        return new org.joml.Vector4f(strength(crops), strength(vines), strength(grass), strength(waves));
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
