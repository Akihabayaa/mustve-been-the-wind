package com.example.dynamicwind;

/** A travelling wave with phase measured at a nearby, movable origin. */
public record FieldMotion(int x, int z, long tick, double heading, double turn,
                          double velocity, double acceleration, double phase, double rate) {
    public static final FieldMotion CALM = new FieldMotion(0, 0, 0, 0, 0, 0, 0, 0, 0);

    public static FieldMotion advance(FieldMotion previous, int x, int z, long tick, Wind wind) {
        double speed = Math.hypot(wind.x(), wind.z());
        double target = Math.atan2(wind.z(), wind.x());
        if (previous == null || tick < previous.tick || tick > previous.tick + 1) {
            return new FieldMotion(x, z, tick, target, 0, speed, 0, 0, rate(speed));
        }
        if (tick == previous.tick) return previous;
        double angle = previous.angle(1);
        double current = previous.speed(1);
        double error = Math.IEEEremainder(target - angle, Math.TAU);
        double delta = speed < 0.01 ? 0 : Math.clamp(error * 0.12, -0.025, 0.025);
        // Preserve the phase at the new origin before turning the wavefront.
        return new FieldMotion(x, z, tick, angle, delta, current, (speed - current) * 0.18,
            previous.phaseAt(x, z, 1), rate(current));
    }

    private static double rate(double speed) {
        return (Math.TAU * 411 / 24000) * Math.clamp(0.65 + 0.35 * speed, 0.65, 1.6);
    }

    public double angle(double partial) { return heading + turn * partial; }
    public double speed(double partial) { return velocity + acceleration * partial; }

    public double phaseAt(double px, double pz, double partial) {
        double a = angle(partial);
        double distance = (px - x) * Math.cos(a) + (pz - z) * Math.sin(a);
        return (phase + partial * rate - 0.42 * distance) % Math.TAU;
    }
}
