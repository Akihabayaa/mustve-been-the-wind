package com.example.dynamicwind;

import java.util.Set;

/** Wind features. Append only, as ordinals are part of the server policy packet. */
public enum WindRule {
    WEATHER, GUSTS, HIGHWAYS, THERMALS, BIOMES, ALTITUDE, TERRAIN, COASTS, TEMPERATURE, PRESSURE, CORIOLIS, BELTS,
    SHELTER, PASSAGES, OPENINGS, COURTYARDS, TUNNELS, VORTICES;

    public static final int STRUCTURE_MASK = mask(Set.of(SHELTER, PASSAGES, OPENINGS, COURTYARDS, TUNNELS, VORTICES));

    public boolean enabled(int disabledMask) {
        return (disabledMask & (1 << ordinal())) == 0;
    }

    static int mask(Set<WindRule> disabled) {
        int mask = 0;
        for (var rule : disabled) mask |= 1 << rule.ordinal();
        return mask;
    }
}
