package com.example.dynamicwind;

/** Dimensionless horizontal wind and upward acceleration in blocks per tick squared. */
public record Wind(double x, double z, double lift) {
    public static final Wind CALM = new Wind(0, 0, 0);

    public static Wind sample(double x, double y, double z, double ticks, double exposure, int seaLevel) {
        double t = ticks / 20;
        double altitude = y - seaLevel;
        // Match the terrain shader's 24,000-tick clock without a jump at rollover.
        double phase = Math.TAU * (ticks % 24000) / 24000;
        double angle = phase * 2 + 0.8 * Math.sin(phase * 7 + z / 600)
            + 0.55 * Math.cos(x / 440 - phase * 4);
        double gust = 0.80 + 0.18 * Math.sin(phase * 48 - x / 35)
            + 0.12 * Math.cos(phase * 83 + z / 28);
        double strength = exposure * gust * Math.clamp(0.65 + altitude / 190, 0.25, 1.45);
        double lift = thermal(x, z, t) * smooth((altitude - 12) / 32)
            * smooth((300 - altitude) / 75) * Math.min(1, strength) * 0.042;
        return new Wind(Math.cos(angle) * strength, Math.sin(angle) * strength, lift);
    }

    // One broad, slowly drifting column per 192-block cell. Its edge never reaches a cell seam.
    private static double thermal(double x, double z, double time) {
        double i = Math.floor(x / 192);
        double j = Math.floor(z / 192);
        double dx = x - (i + 0.5) * 192 - 36 * Math.sin(i * 42 + j * 13 + time / 49);
        double dz = z - (j + 0.5) * 192 - 36 * Math.cos(i * 17 - j * 37 + time / 61);
        return smooth(1 - (dx * dx + dz * dz) / (52 * 52));
    }

    private static double smooth(double value) {
        double a = Math.clamp(value, 0, 1);
        return a * a * (3 - 2 * a);
    }

    public double speedFactor(double vx, double vz) {
        double along = (vx * x + vz * z) / Math.max(0.1, Math.hypot(vx, vz));
        // Stay below vanilla horizontal drag even with a sustained tailwind.
        return 1 + Math.clamp(along * 0.005, -0.008, 0.006);
    }
}
