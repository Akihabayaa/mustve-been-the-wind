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
        return new Wind(Math.sin(radians) * speed / 10, -Math.cos(radians) * speed / 10,
            updraft ? 0.048 : 0, highway ? 1 : 0);
    }

    public static Wind sample(double x, double y, double z, double ticks, double exposure, int seaLevel) {
        return sample(x, y, z, ticks, exposure, seaLevel, 0, 0);
    }

    public static Wind sample(double x, double y, double z, double ticks, double exposure,
                              int seaLevel, double rain, double thunder) {
        double t = ticks / 20;
        double altitude = y - seaLevel;
        // Match the terrain shader's 24,000-tick clock without a jump at rollover.
        double phase = Math.TAU * (ticks % 24000) / 24000;
        double angle = phase * 2 + 0.8 * Math.sin(phase * 7 + z / 600)
            + 0.55 * Math.cos(x / 440 - phase * 4);
        double gust = 0.80 + 0.18 * Math.sin(phase * 48 - x / 35)
            + 0.12 * Math.cos(phase * 83 + z / 28);
        double storm = 0.5 * rain + 0.75 * thunder;
        angle += storm * 0.24 * Math.sin(t / 9 + x / 110 + z / 180);
        double altitudeScale = Math.clamp(0.65 + altitude / 190, 0.25, 1.45);
        double air = smooth((altitude - 4) / 23) * smooth((310 - altitude) / 70);
        double east = Math.cos(angle), south = Math.sin(angle);
        // Two sets of meandering lanes. Prefer the one running along the regional wind.
        double acrossZ = lane(z + 14 * Math.sin(x / 65 + t / 45));
        double acrossX = lane(x + 14 * Math.cos(z / 65 - t / 45));
        double highway = air * (east * east * acrossZ + south * south * acrossX);
        double strength = exposure * gust * altitudeScale * (1 + storm) * (1 + 1.15 * highway);
        double lift = thermal(x, z, t) * air * Math.min(1, strength * 1.35) * 0.048;
        // Bend the flow toward the active lane without changing its speed.
        east *= 1 + air * acrossZ;
        south *= 1 + air * acrossX;
        double scale = strength / Math.hypot(east, south);
        return new Wind(east * scale, south * scale, lift, highway);
    }

    private static double lane(double across) {
        return smooth(1 - Math.abs(Math.IEEEremainder(across, 96)) / 32);
    }

    // Keep the entire drifting column within its cell to avoid discontinuities.
    private static double thermal(double x, double z, double time) {
        double i = Math.floor(x / 112);
        double j = Math.floor(z / 112);
        double dx = x - (i + 0.5) * 112 - 9 * Math.sin(i * 42 + j * 13 + time / 49);
        double dz = z - (j + 0.5) * 112 - 9 * Math.cos(i * 17 - j * 37 + time / 61);
        return smooth(1 - (dx * dx + dz * dz) / (46 * 46));
    }

    private static double smooth(double value) {
        double a = Math.clamp(value, 0, 1);
        return a * a * (3 - 2 * a);
    }

    public double speedFactor(double vx, double vz) {
        double along = (vx * x + vz * z) / Math.max(0.1, Math.hypot(vx, vz));
        // Stay below vanilla horizontal drag even with a sustained tailwind.
        return 1 + Math.clamp(along * 0.005, -0.012, 0.007 + 0.002 * highway);
    }
}
