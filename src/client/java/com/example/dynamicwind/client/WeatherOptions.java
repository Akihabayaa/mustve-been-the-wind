package com.example.dynamicwind.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** An override replaces just one effect in one weather type. Missing rows inherit live defaults. */
public final class WeatherOptions {
    public enum Effect {
        RAIN("Rain"), SNOW("Snow"), SAND("Sand"), SHRUB("Shrubs");

        final String label;
        Effect(String label) { this.label = label; }
    }

    static final String ALL = "*";
    static final Style DEFAULT = new Style(true, 100, 100);

    public record Style(boolean enabled, int density, int size) {
        public Style {
            density = Math.clamp(density, 0, 250);
            size = Math.clamp(size, 25, 200);
        }
    }

    private final Map<String, EnumMap<Effect, Style>> rain = new HashMap<>();
    private final Map<String, EnumMap<Effect, Style>> thunder = new HashMap<>();

    private Map<String, EnumMap<Effect, Style>> profiles(boolean storm) {
        return storm ? thunder : rain;
    }

    boolean custom(String biome, boolean storm, Effect effect) {
        var row = profiles(storm).get(biome);
        return row != null && row.get(effect) != null;
    }

    Style get(String biome, boolean storm, Effect effect) {
        var map = profiles(storm);
        var row = map.get(biome);
        if (row != null && row.get(effect) != null) return row.get(effect);
        var defaults = map.get(ALL);
        return defaults == null || defaults.get(effect) == null ? DEFAULT : defaults.get(effect);
    }

    public static WeatherOptions current() {
        return WindBiomes.SETTINGS.weather;
    }

    public Style at(ClientLevel level, BlockPos pos, boolean storm, Effect effect) {
        var map = profiles(storm);
        if (map.isEmpty()) return DEFAULT;
        String biome = map.size() == 1 && map.containsKey(ALL) ? ALL : level.getBiome(pos).getRegisteredName();
        return get(biome, storm, effect);
    }

    void set(String biome, boolean storm, Effect effect, Style value) {
        profiles(storm).computeIfAbsent(biome, k -> new EnumMap<>(Effect.class)).put(effect, value);
    }

    void reset(String biome, boolean storm) {
        profiles(storm).remove(biome);
    }

    void migrate(Effect effect, boolean enabled) {
        if (enabled) return;
        var off = new Style(false, 100, 100);
        set(ALL, false, effect, off);
        set(ALL, true, effect, off);
    }
}
