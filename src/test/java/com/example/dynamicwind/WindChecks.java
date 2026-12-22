package com.example.dynamicwind;

public final class WindChecks {
    public static void main(String[] args) {
        Wind east = Wind.forced(10, 90, false, false);
        check(east.speed() == 10 && east.bearing() == 90, "manual speed and direction");
        check(Wind.forced(0, 0, false, false) == Wind.CALM, "manual calm");
        check(Wind.forced(15, 180, false, true).lift() == 0.048, "manual uplift");
        check(Wind.forced(15, 270, true, false).highway() == 1, "manual lane");
        check(east.speedFactor(1, 0) > 1, "tailwind");
        check(east.speedFactor(-1, 0) < 1, "headwind");
        check(east.speedFactor(0, 1) == 1, "crosswind");
        check(east.speedFactor(0, 0) == 1, "stationary");
        Wind high = Wind.sample(56, 155, 65, 0, 1, 63);
        Wind low = Wind.sample(56, 63, 65, 0, 1, 63);
        Wind forest = Wind.sample(56, 155, 65, 0, 0.6, 63);
        Wind wet = Wind.sample(56, 155, 65, 0, 1, 63, 1, 0);
        Wind storm = Wind.sample(56, 155, 65, 0, 1, 63, 1, 1);
        check(wet.speed() > high.speed() && storm.speed() > wet.speed(), "weather");
        check(speed(high) > speed(low), "elevation");
        check(speed(high) > speed(forest), "biome exposure");
        check(high.lift() > 0.025 && low.lift() == 0, "column core");
        check(Wind.sample(0, 155, 0, 0, 1, 63).lift() == 0, "outside column");
        check(!high.equals(Wind.sample(56, 155, 65, 900, 1, 63)), "changing wind");
        int lanes = 0, columns = 0;
        for (int x = -512; x < 512; x += 8) {
            for (int z = -512; z < 512; z += 8) {
                Wind sample = Wind.sample(x, 155, z, 1250, 1, 63);
                if (sample.highway() > 0.4) lanes++;
                if (sample.lift() > 0.005) columns++;
            }
        }
        check(lanes > 4096 && columns > 4096, "stream coverage at cruising altitude");
        System.out.printf("At Y 155, highways %.1f%% and updrafts %.1f%%%n",
            lanes * 100.0 / 16384, columns * 100.0 / 16384);
        for (int i = -5000; i <= 5000; i++) {
            Wind w = Wind.sample(i, 250, -i, i * 10, 1.35, 63);
            double factor = w.speedFactor(0.7, -0.8);
            check(factor >= 0.988 && factor <= 1.0091, "bounded speed");
            check(w.lift() >= 0 && w.lift() <= 0.048, "bounded lift");
        }
    }

    private static double speed(Wind wind) {
        return Math.hypot(wind.x(), wind.z());
    }

    private static void check(boolean passed, String name) {
        if (!passed) throw new AssertionError(name);
    }
}
