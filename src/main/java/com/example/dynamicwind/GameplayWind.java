package com.example.dynamicwind;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Server-owned gameplay preferences. The integrated server shares its config with the local UI. */
public final class GameplayWind {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
        .resolve("mustve-been-the-wind-gameplay.json");
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private record Settings(boolean projectiles, boolean fire) {}
    private static volatile Settings settings = load();

    private GameplayWind() {}

    private static Settings load() {
        var defaults = new Settings(false, false);
        if (!Files.exists(FILE)) {
            save(defaults);
            return defaults;
        }
        try (var reader = Files.newBufferedReader(FILE)) {
            var loaded = JSON.fromJson(reader, Settings.class);
            return loaded == null ? defaults : loaded;
        } catch (IOException | JsonParseException ex) {
            MustVeBeenTheWind.LOGGER.warn("Could not read gameplay wind preferences", ex);
            return defaults;
        }
    }

    private static void save(Settings value) {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, JSON.toJson(value));
        } catch (IOException ex) {
            MustVeBeenTheWind.LOGGER.warn("Could not save gameplay wind preferences", ex);
        }
    }

    public static boolean projectiles() { return settings.projectiles(); }
    public static boolean fire() { return settings.fire(); }

    public static void setProjectiles(boolean value) {
        settings = new Settings(value, fire());
        save(settings);
    }

    public static void setFire(boolean value) {
        settings = new Settings(projectiles(), value);
        save(settings);
    }

    public static boolean allowed(ServerLevel level) {
        var server = level.getServer();
        return server.isDedicatedServer() || !server.isPublished();
    }

    public static void deflect(Projectile projectile) {
        if (!projectiles() || !(projectile.level() instanceof ServerLevel level) || !allowed(level)
                || projectile.noPhysics || projectile.isInLava() || projectile.onGround()
                || projectile.getDeltaMovement().lengthSqr() < 1.0e-6) return;
        Wind wind = WindField.at(projectile, 0);
        if (wind == Wind.CALM) return;
        // Limit drift to 0.012 blocks/tick per tick, leaving the projectile's gravity intact.
        double factor = 0.004 / Math.max(1, wind.speed() / 30);
        projectile.setDeltaMovement(projectile.getDeltaMovement().add(
            wind.x() * factor, wind.lift() * 0.08, wind.z() * factor));
        projectile.needsSync = true;
    }
}
