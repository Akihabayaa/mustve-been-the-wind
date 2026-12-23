package com.example.dynamicwind.client;

import com.example.dynamicwind.MustVeBeenTheWind;
import com.example.dynamicwind.Wind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.data.AtlasIds;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class WindDebris extends SingleQuadParticle {
    private static final RandomSource RNG = RandomSource.create();
    private static final int[] AUTUMN = {0xffb76228, 0xffdc953d, 0xff995330, 0xffe6bc53};
    private final WindParticles.Vortex vortex;
    private final double phase, radius;
    private final Vec3 start, travel;

    static void petal(Minecraft mc, BlockPos pos, Wind wind, boolean pink) {
        String kind = pink ? "pink_petal" : RNG.nextBoolean() ? "white_petal" : "yellow_petal";
        var sprite = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES)
            .getSprite(MustVeBeenTheWind.id(kind));
        Vec3 travel = new Vec3(wind.x(), 0, wind.z()).normalize().scale(Math.min(12, wind.speed() * 0.32));
        mc.particleEngine.add(new WindDebris(mc.level, sprite, Vec3.atBottomCenterOf(pos).add(0, 0.32, 0),
            travel, null, 0xffffffff));
    }

    static void spin(Minecraft mc, WindParticles.Vortex vortex, boolean reduced, boolean red) {
        var atlas = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
        boolean sand = vortex.kind != WindParticles.Kind.LITTER;
        int count = switch (vortex.kind) {
            case LITTER -> 16;
            case SHORE -> 24;
            case DUST -> 32;
        };
        if (reduced) count /= 2;
        for (int i = 0; i < count; i++) {
            var sprite = atlas.getSprite(sand ? MustVeBeenTheWind.id("sand_grains")
                : Identifier.withDefaultNamespace("leaf_" + RNG.nextInt(12)));
            int tint = sand ? (red ? 0xffe68951 : 0xffffe7a9) : AUTUMN[RNG.nextInt(AUTUMN.length)];
            mc.particleEngine.add(new WindDebris(mc.level, sprite, vortex.center, Vec3.ZERO, vortex, tint));
        }
    }

    private WindDebris(ClientLevel level, TextureAtlasSprite sprite, Vec3 start, Vec3 travel,
                       WindParticles.Vortex vortex, int tint) {
        super(level, start.x, start.y, start.z, sprite);
        this.vortex = vortex;
        this.start = start;
        this.travel = travel;
        phase = random.nextDouble() * Math.TAU;
        radius = 0.3 + random.nextDouble() * 0.7;
        lifetime = vortex == null ? 34 + random.nextInt(12) : vortex.duration;
        quadSize = vortex == null ? 0.085f : vortex.kind == WindParticles.Kind.LITTER ? 0.105f : 0.125f;
        setSize(0.06f, 0.06f);
        setColor((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f);
    }

    @Override
    public Layer getLayer() {
        return Layer.OPAQUE;
    }

    @Override
    public void tick() {
        if (++age >= lifetime || onGround || (vortex != null && vortex.finished)) {
            remove();
            return;
        }
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        roll += 0.14f;
        double t = (double) age / lifetime;
        Vec3 target;
        if (vortex == null) {
            double arc = 4 * t * (1 - t);
            double wobble = 0.32 * arc;
            target = start.add(travel.scale(t)).add(wobble * Math.sin(phase + age * 0.2),
                arc * (0.65 + radius * 0.5) - 0.2 * t, wobble * Math.cos(phase + age * 0.2));
        } else {
            double envelope = Math.min(1, Math.min(t * 5, (1 - t) * 4));
            double height = envelope * (0.25 + 2.45 * radius + 1.65 * vortex.rise)
                * (0.79 + 0.21 * Math.sin(phase + age * 0.085));
            if (vortex.kind == WindParticles.Kind.DUST) height *= 1.8;
            double spread = switch (vortex.kind) {
                case LITTER -> 0.12 + Math.min(0.84, 0.29 * height);
                case SHORE -> 0.12 + 0.32 * height;
                case DUST -> 0.18 + 0.2 * height;
            };
            double angle = phase + vortex.spin + 0.32 * Math.sin(phase + age * 0.07);
            target = vortex.center.add(spread * Math.cos(angle), height, spread * Math.sin(angle));
        }
        move(target.x - x, target.y - y, target.z - z);
        if (target.distanceToSqr(x, y, z) > 0.12) remove();
    }
}
