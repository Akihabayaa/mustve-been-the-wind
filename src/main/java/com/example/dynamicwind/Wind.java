package com.example.dynamicwind;

/** Dimensionless horizontal wind and upward acceleration in blocks per tick squared. */
public record Wind(double x, double z, double lift, double highway) {
    public static final Wind CALM = new Wind(0, 0, 0, 0);

    public double speed() {
        return Math.hypot(x, z) * 10;
    }

    public double bearing() {
        return speed() == 0 ? 0 : (Math.toDegrees(Math.atan2(x, -z)) + 360) % 360;
    }

    public static Wind forced(int speed, int bearing, boolean highway, boolean updraft) {
        double radians = Math.toRadians(bearing);
        if (speed == 0 && !updraft) return CALM;
        // Keep cardinal flow exactly axial so an orthogonal wall cannot seed a wake.
        double east = bearing % 180 == 0 ? 0 : Math.sin(radians) * speed / 10;
        double south = (bearing - 90) % 180 == 0 ? 0 : -Math.cos(radians) * speed / 10;
        return new Wind(east, south,
            updraft ? 0.048 : 0, highway ? 1 : 0);
    }

    public static Wind sample(double x, double y, double z, double ticks, double exposure, int seaLevel) {
        return sample(x, y, z, ticks, exposure, seaLevel, 0, 0);
    }

    public static Wind sample(double x, double y, double z, double ticks, double exposure,
                              int seaLevel, double rain, double thunder) {
        return sample(x, y, z, ticks, exposure, seaLevel, rain, thunder, true, true, true, true);
    }

    static Wind sample(double x, double y, double z, double ticks, double exposure, int seaLevel,
                       double rain, double thunder, boolean altitudeEffect, boolean gusts,
                       boolean lanes, boolean thermals) {
        double t = ticks / 20;
        double altitude = y - seaLevel;
        // Match the terrain shader's 24,000-tick clock without a jump at rollover.
        double phase = Math.TAU * (ticks % 24000) / 24000;
        double angle = phase * 2 + 0.8 * Math.sin(phase * 7 + z / 600)
            + 0.55 * Math.cos(x / 440 - phase * 4);
        double gust = gusts ? 0.80 + 0.18 * Math.sin(phase * 48 - x / 35)
            + 0.12 * Math.cos(phase * 83 + z / 28) : 0.80;
        double storm = 0.5 * rain + 0.75 * thunder;
        angle += storm * 0.24 * Math.sin(t / 9 + x / 110 + z / 180);
        double altitudeScale = altitudeEffect ? Math.clamp(0.65 + altitude / 190, 0.25, 1.45) : 0.65;
        double air = smooth((altitude - 4) / 23) * smooth((310 - altitude) / 70);
        double east = Math.cos(angle), south = Math.sin(angle);
        // Fast air follows the zero contours of a drifting field. Different scales,
        // rotations and drift speeds let the lanes meander, join and separate.
        double contour = lanes && air > 0 ? streamField(x, z, t) : 1;
        double highway = air * smooth(1 - Math.abs(contour) / 0.42);
        double strength = exposure * gust * altitudeScale * (1 + storm) * (1 + 1.15 * highway);
        double lift = thermals ? thermal(x, z, t) * air * Math.min(1, strength * 1.35) * 0.048 : 0;
        if (highway > 0) {
            // Reduce the velocity component across the contour. The denominator
            // damps turns where the gradient fades, including at lane junctions.
            double dx = streamField(x + 1, z, t) - contour;
            double dz = streamField(x, z + 1, t) - contour;
            double across = 0.52 * highway * (east * dx + south * dz) / (dx * dx + dz * dz + 0.000064);
            east -= across * dx;
            south -= across * dz;
        }
        double scale = strength / Math.hypot(east, south);
        return new Wind(east * scale, south * scale, lift, highway);
    }

    private static double streamField(double x, double z, double time) {
        return noise((0.87 * x + 0.49 * z - 0.42 * time) / 115, (0.87 * z - 0.49 * x + 0.25 * time) / 115)
            + 0.4 * noise((0.6 * x - 0.8 * z + 0.19 * time) / 53, (0.8 * x + 0.6 * z - 0.31 * time) / 53);
    }

    // Independent broad warm patches with finer eddies around their edges.
    private static double thermal(double x, double z, double time) {
        double warmth = noise((0.78 * x - 0.63 * z - 0.7 * time) / 74 + 2.2,
            (0.63 * x + 0.78 * z - 0.4 * time) / 74 - 1.6)
            + 0.39 * noise((0.38 * x + 0.92 * z + 0.3 * time) / 36,
                (0.92 * x - 0.38 * z - 0.27 * time) / 36);
        return smooth((warmth - 0.02) / 0.45);
    }

    private static double noise(double x, double z) {
        int i = (int) Math.floor(x), j = (int) Math.floor(z);
        double a = smooth(x - i), b = smooth(z - j);
        double north = (1 - a) * corner(i, j) + a * corner(i + 1, j);
        double south = (1 - a) * corner(i, j + 1) + a * corner(i + 1, j + 1);
        return (1 - b) * north + b * south;
    }

    // Deterministic values in [-1, 1) without a repeating texture or mutable random state.
    private static double corner(int i, int j) {
        int h = i * 0x1f1f1f1f ^ j * 0x7f4a7c15 ^ 0x989bc053;
        h = (h ^ (h >>> 16)) * 0x7feb352d;
        h = (h ^ (h >>> 15)) * 0x846ca68b;
        return (h ^ (h >>> 16)) / 2147483648.0;
    }

    private static double smooth(double value) {
        double a = Math.clamp(value, 0, 1);
        return a * a * (3 - 2 * a);
    }

    // Let updrafts support an established glide. A stationary wing cannot generate lift.
    public double glideLift(double vx, double vy, double vz) {
        double vertical = Math.clamp(1 - vy / 0.2, 0, 1);
        if (lift <= 0) return lift * vertical;
        double efficiency = smooth((Math.hypot(vx, vz) - 0.25) / 0.75);
        return lift * 0.45 * efficiency * vertical;
    }

    public double speedFactor(double vx, double vz) {
        double along = (vx * x + vz * z) / Math.max(0.1, Math.hypot(vx, vz));
        // Stay below vanilla horizontal drag even with a sustained tailwind.
        return 1 + Math.clamp(along * 0.005, -0.012, 0.007 + 0.002 * highway);
    }
}
