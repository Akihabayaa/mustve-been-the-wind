package com.example.dynamicwind;

public final class WindChecks {
    public static void main(String[] args) {
        StructureWindChecks.run();
        Wind east = Wind.forced(10, 90, false, false);
        check(east.z() == 0 && Wind.forced(10, 180, false, false).x() == 0, "exact axial wind");
        Wind thermal = Wind.forced(40, 90, false, true);
        check(thermal.glideLift(0, -0.02, 0) == 0 && thermal.glideLift(0.15, 0, 0.2) == 0, "no hovering");
        double full = thermal.glideLift(1, 0, 0);
        check(full > 0 && full < thermal.lift() / 2 && thermal.glideLift(0.5, 0, 0) < full, "glide speed ramp");
        check(thermal.glideLift(0, 0, 1) == full && thermal.glideLift(1, 0.2, 0) == 0, "bounded climb");
        checkTerrain(east);
        checkFieldMotion();
        Wind uniform = Wind.sample(56, 155, 65, 0, 1, 63, 0, 0, false, false, false, false);
        check(uniform.highway() == 0 && uniform.lift() == 0 && Math.abs(uniform.speed() - 5.2) < 1e-8,
            "disable altitude, gusts, lanes and thermals");
        check(Atmosphere.at(23, 100, -5000, 2000, 6000, 1, 63, 1, 1, false)
            .apply(uniform, false, false, false, false).equals(uniform), "disable atmospheric effects");
        checkAtmosphere();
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
        int lanes = 0, columns = 0, changedLanes = 0, changedThermals = 0;
        for (int x = -512; x < 512; x += 8) {
            for (int z = -512; z < 512; z += 8) {
                Wind sample = Wind.sample(x, 155, z, 1250, 1, 63);
                if (sample.highway() > 0.4) lanes++;
                if (sample.lift() > 0.005) columns++;
                // The old layout repeated every 96 blocks for lanes and 112 for thermals.
                Wind nextLane = Wind.sample(x + 96, 155, z + 96, 1250, 1, 63);
                Wind nextThermal = Wind.sample(x + 112, 155, z + 112, 1250, 1, 63);
                if (Math.abs(sample.highway() - nextLane.highway()) > 0.35) changedLanes++;
                if (Math.abs(sample.lift() - nextThermal.lift()) > 0.015) changedThermals++;
                Wind repeat = Wind.sample(x, 155, z, 1250, 1, 63);
                check(sample.equals(repeat), "sampling order must not affect the forecast");
            }
        }
        check(lanes > 4096 && columns > 4096, "stream coverage at cruising altitude");
        check(changedLanes > 4096 && changedThermals > 4096, "avoid fixed repeating wind cells");
        System.out.printf("At Y 155, highways %.1f%% and updrafts %.1f%%%n",
            lanes * 100.0 / 16384, columns * 100.0 / 16384);
        for (int i = -5000; i <= 5000; i++) {
            Wind w = Wind.sample(i, 250, -i, i * 10, 1.35, 63);
            double factor = w.speedFactor(0.7, -0.8);
            check(factor >= 0.988 && factor <= 1.0091, "bounded speed");
            check(w.lift() >= 0 && w.lift() <= 0.048, "bounded lift");
        }
    }

    private static void checkFieldMotion() {
        FieldMotion near = null, far = null;
        // A rotating wind of constant magnitude must not speed up with distance from spawn.
        for (int tick = 0; tick < 2400; tick++) {
            double a = tick * 0.007;
            Wind wind = new Wind(Math.cos(a), Math.sin(a), 0, 0);
            int x = tick / 7, z = -tick / 13;
            var before = far;
            near = FieldMotion.advance(near, x, z, tick, wind);
            far = FieldMotion.advance(far, x + 12000000, z - 18000000, tick, wind);
            check(near.phaseAt(x + 3, z - 5, 0.4) == far.phaseAt(x + 12000003, z - 18000005, 0.4),
                "field phase independent of world coordinates");
            if (before != null) {
                double end = before.phaseAt(12000007, -18000008, 1);
                double start = far.phaseAt(12000007, -18000008, 0);
                check(Math.abs(Math.IEEEremainder(start - end, Math.TAU)) < 1e-10, "continuous field across ticks");
                check(Math.abs(far.rate() - before.rate()) < 1e-10, "steady wave speed while turning");
            }
        }
    }

    private static void checkAtmosphere() {
        Atmosphere noon = Atmosphere.at(0, 100, 0, 0, 6000, 0.8, 63, 0, 0, false);
        Atmosphere night = Atmosphere.at(0, 100, 0, 0, 18000, 0.8, 63, 0, 0, false);
        Atmosphere sea = Atmosphere.at(0, 100, 0, 0, 6000, 0.8, 63, 0, 0, true);
        Atmosphere cold = Atmosphere.at(0, 100, 0, 0, 6000, -0.5, 63, 0, 0, false);
        Atmosphere low = Atmosphere.at(340 * Math.PI, 100, 0, 0, 6000, 0.8, 63, 0, 0, false);
        Wind column = Wind.forced(10, 90, false, true);
        check(noon.temperature() > sea.temperature() && sea.temperature() > night.temperature(), "daily range");
        check(noon.apply(column).lift() > night.apply(column).lift(), "daytime thermal");
        check(noon.apply(column).lift() > cold.apply(column).lift(), "biome convection");
        check(noon.apply(column).speed() > cold.apply(column).speed(), "warm surface mixing");
        check(low.pressure() < noon.pressure() && low.apply(Wind.CALM).lift() > 0
            && noon.apply(Wind.CALM).lift() < 0, "pressure motion");
        Wind east = Wind.forced(10, 90, false, false);
        for (int sign : new int[]{-1, 1}) {
            Atmosphere air = Atmosphere.at(0, 90, sign * 4000, 0, 6000, 0.8, 63, 0, 0, false);
            double turn = air.apply(east).z() - air.apply(Wind.CALM).z();
            check(turn * sign < 0, "hemispheric deflection");
        }
    }

    private static void checkTerrain(Wind east) {
        Wind flat = TerrainWind.adjust(east, 0, 5, 0, 0, 0, 0, 0, 0, 0);
        Wind slope = TerrainWind.adjust(east, 0, 5, 12, 0, 7, 0, 0, 0, 0);
        Wind lee = TerrainWind.adjust(east, 0, 5, 0, 12, 0, 0, 0, 0, 0);
        Wind ridge = TerrainWind.adjust(east, 0, 5, -12, -12, 0, 0, 0, 0, 0);
        Wind forest = TerrainWind.adjust(east, 0, 5, 0, 0, 0, 0, 1, 0, 0);
        Wind pass = TerrainWind.adjust(east, 0, 5, 0, 0, 10, 10, 0, 0, 0);
        check(slope.lift() > 0.02 && slope.z() < -0.1, "windward lift and turn away from high flank");
        check(lee.speed() < flat.speed() && lee.lift() < 0, "lee shelter");
        check(forest.speed() < flat.speed(), "canopy friction");
        check(pass.speed() > flat.speed() && ridge.speed() > flat.speed(), "pass and crest speedup");
        Wind noon = TerrainWind.adjust(Wind.CALM, 1, 0, 0, 0, 0, 0, 0, 1, 0);
        Wind night = TerrainWind.adjust(Wind.CALM, -1, 0, 0, 0, 0, 0, 0, 1, 0);
        check(noon.x() < 0 && night.x() > 0, "coastal reversal");
    }

    private static double speed(Wind wind) {
        return Math.hypot(wind.x(), wind.z());
    }

    private static void check(boolean passed, String name) {
        if (!passed) throw new AssertionError(name);
    }
}
