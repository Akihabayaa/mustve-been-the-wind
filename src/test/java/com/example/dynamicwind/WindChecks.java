package com.example.dynamicwind;

public final class WindChecks {
    public static void main(String[] args) {
        Wind east = new Wind(1, 0, 0);
        check(east.speedFactor(1, 0) > 1, "tailwind");
        check(east.speedFactor(-1, 0) < 1, "headwind");
        check(east.speedFactor(0, 1) == 1, "crosswind");
        check(east.speedFactor(0, 0) == 1, "stationary");
        Wind high = Wind.sample(96, 155, 132, 0, 1, 63);
        Wind low = Wind.sample(96, 63, 132, 0, 1, 63);
        Wind forest = Wind.sample(96, 155, 132, 0, 0.6, 63);
        check(speed(high) > speed(low), "elevation");
        check(speed(high) > speed(forest), "biome exposure");
        check(high.lift() > 0.025 && low.lift() == 0, "column core");
        check(Wind.sample(0, 155, 0, 0, 1, 63).lift() == 0, "outside column");
        check(!high.equals(Wind.sample(96, 155, 132, 900, 1, 63)), "changing wind");
        for (int i = -5000; i <= 5000; i++) {
            Wind w = Wind.sample(i, 250, -i, i * 10, 1.35, 63);
            double factor = w.speedFactor(0.7, -0.8);
            check(factor >= 0.992 && factor <= 1.006, "bounded speed");
            check(w.lift() >= 0 && w.lift() <= 0.042, "bounded lift");
        }
    }

    private static double speed(Wind wind) {
        return Math.hypot(wind.x(), wind.z());
    }

    private static void check(boolean passed, String name) {
        if (!passed) throw new AssertionError(name);
    }
}
