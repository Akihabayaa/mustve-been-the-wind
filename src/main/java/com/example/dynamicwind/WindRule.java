package com.example.dynamicwind;

import java.util.Set;

/** Natural wind features. Ordinals are part of the server policy packet. */
public enum WindRule {
    WEATHER, GUSTS, HIGHWAYS, THERMALS, BIOMES, ALTITUDE, TERRAIN, COASTS, TEMPERATURE, PRESSURE, CORIOLIS, BELTS;

    static int mask(Set<WindRule> disabled) {
        int mask = 0;
        for (var rule : disabled) mask |= 1 << rule.ordinal();
        return mask;
    }
}
