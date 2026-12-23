package com.example.dynamicwind;

/** A game-scale pressure field. X is east, Z south, with the equator at Z = 0. */
public record Atmosphere(double temperature, double pressure, double heating,
                         double pressureEast, double pressureSouth, double latitude,
                         double convection, double stability) {
    public static Atmosphere at(double x, double y, double z, double gameTicks, double daylightTicks,
                                double biomeTemperature, int seaLevel, double rain, double thunder, boolean ocean) {
        double daylight = Math.sin(Math.TAU * (daylightTicks % 24000) / 24000);
        double heating = daylight * (1 - 0.48 * rain - 0.16 * thunder);
        double altitude = y - seaLevel;
        double latitude = Math.tanh(-z / 6400);
        // Drifting pressure systems. The negative spatial gradient drives air toward lows.
        double a = x / 340 - gameTicks / 4600;
        double b = z / 420 + gameTicks / 7500;
        double pattern = Math.cos(a) * Math.cos(b);
        double anomaly = 13 * pattern - 6 * rain - 9 * thunder;
        double temperature = 3 + biomeTemperature * 17 - altitude * 0.065
            + (ocean ? 1.8 : 7.5) * heating + 0.15 * anomaly - 2 * rain;
        double warmth = Math.clamp((temperature + 10) / 35, 0.15, 1.4);
        double convection = (ocean ? 0.52 : 1) * warmth * Math.max(0, heating);
        double stability = Math.clamp(anomaly / 15, -1, 1);
        return new Atmosphere(temperature, 1013.25 + anomaly, heating,
            0.42 * Math.sin(a) * Math.cos(b), 0.34 * Math.cos(a) * Math.sin(b),
            latitude, convection, stability);
    }

    public Wind apply(Wind base) {
        return apply(base, true, true, true, true);
    }

    Wind apply(Wind base, boolean belts, boolean rotation, boolean pressureEffect, boolean temperatureEffect) {
        double lat = Math.abs(latitude);
        // Smooth transitions between tropical easterlies, westerlies and polar easterlies.
        double middle = Math.clamp(Math.min((lat - 0.25) / 0.12, (0.76 - lat) / 0.15), 0, 1);
        double zonal = -0.32 + 0.73 * middle;
        double meridional = latitude * (0.32 - 0.57 * middle);
        // More turbulent mixing over warm sunlit land brings faster air down to the surface.
        double stable = pressureEffect ? stability : 0;
        double mixing = Math.clamp((temperatureEffect ? 0.94 + 0.09 * heating + 0.1 * convection : 1)
            - 0.15 * stable, 0.6, 1.3);
        double east = (base.x() + (belts ? zonal : 0) + (pressureEffect ? pressureEast : 0)) * mixing;
        double south = (base.z() + (belts ? meridional : 0) + (pressureEffect ? pressureSouth : 0)) * mixing;
        double turn = rotation ? latitude * 0.48 : 0;
        // A positive rotation in east/south coordinates turns right in the north.
        double c = Math.cos(turn), s = Math.sin(turn);
        double lift = base.lift() * (temperatureEffect ? 0.34 + 0.76 * convection : 1) - 0.005 * stable;
        return new Wind(east * c - south * s, south * c + east * s,
            Math.clamp(lift, -0.01, 0.048), base.highway());
    }
}
