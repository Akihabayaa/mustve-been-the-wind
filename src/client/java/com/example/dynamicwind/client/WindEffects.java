package com.example.dynamicwind.client;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class WindEffects {
    private static final RandomSource RANDOM = RandomSource.create();
    private static final List<Ribbon> RIBBONS = new ArrayList<>();
    private static final List<GroundStreak> GROUND = new ArrayList<>(2);
    private static Tailwind sound;
    private static int retry;

    static void tick(Minecraft client) {
        var settings = WindSettings.INSTANCE;
        settings.sampleTerrain(client);
        var level = client.level;
        var player = client.player;
        if (level == null || player == null || level.dimension() != Level.OVERWORLD) {
            GROUND.clear();
            RIBBONS.clear();
            if (sound != null) client.getSoundManager().stop(sound);
            sound = null;
            retry = 0;
            return;
        }

        float target = 0;
        if (WindSettings.INSTANCE.sound && player.isFallFlying()) {
            Vec3 v = player.getDeltaMovement();
            Wind wind = WindField.at(player, 0);
            double push = (wind.x() * v.x + wind.z() * v.z) / Math.max(0.35, v.horizontalDistance());
            target = (float) Math.clamp(push * 0.39, 0, 0.8) * Math.clamp(settings.flightVolume, 0, 100) / 100f;
        }
        var manager = client.getSoundManager();
        if (sound != null && (sound.isStopped() || !manager.isActive(sound))) sound = null;
        if (retry > 0) retry--;
        if (sound == null && target > 0.04 && retry == 0) {
            sound = new Tailwind(target);
            manager.play(sound);
            retry = 15; // Bound retries when audio is muted or the device is unavailable.
        }
        if (sound != null) sound.target = target;

        // Keep ground cues separate from the denser high-altitude ribbons.
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
        double clearance = player.getY() - surface;
        if (!WindSettings.INSTANCE.streaks) {
            GROUND.clear();
            RIBBONS.clear();
            return;
        }
        if (player.onGround() || clearance < 8) {
            RIBBONS.clear();
            if (settings.groundStreaks) groundStreaks(client, level);
            else GROUND.clear();
            return;
        }
        GROUND.clear();
        Vec3 eye = player.getEyePosition();
        long now = level.getGameTime();
        double visibility = Math.clamp((clearance - 6) / 22, 0, 1);
        RIBBONS.removeIf(r -> !(r.spiral ? settings.spirals : settings.highways) || !r.draw(level, eye, now, visibility));
        if (!settings.spirals && !settings.highways) return;
        if (client.isPaused()) return;

        // Probe a fixed number of nearby locations instead of scanning the volume.
        int budget = (int) (48 * visibility);
        for (int i = 0; i < 4 && RIBBONS.size() < budget; i++) {
            double radius = i < 2 ? 19 : 49;
            Vec3 center = eye.add(offset(radius), offset(radius * 0.65) + 6, offset(radius));
            BlockPos pos = BlockPos.containing(center);
            if (!open(level, pos)) continue;
            Wind wind = WindField.at(level, pos);
            double rise = wind.lift() / 0.048;
            boolean lane = settings.highways && wind.highway() >= 0.15;
            boolean column = settings.spirals && rise >= 0.1;
            if (!lane && !column) continue;
            boolean spiral = column && (!lane || RANDOM.nextBoolean());
            RIBBONS.add(new Ribbon(center, wind, spiral, now, offset(Math.PI)));
        }
    }

    private static void groundStreaks(Minecraft client, ClientLevel level) {
        long now = level.getGameTime();
        GROUND.removeIf(streak -> !streak.draw(level, now));
        if (client.isPaused() || now % 24 != 0 || GROUND.size() >= 2) return;
        var player = client.player;
        double yaw = Math.toRadians(player.getYRot()) + offset(0.65);
        double distance = 5 + RANDOM.nextDouble() * 6;
        double x = player.getX() - Math.sin(yaw) * distance;
        double z = player.getZ() + Math.cos(yaw) * distance;
        int floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
        if (Math.abs(floor - player.getY()) > 4) return;
        Vec3 center = new Vec3(x, floor + 0.5 + RANDOM.nextDouble() * 1.2, z);
        BlockPos pos = BlockPos.containing(center);
        if (!open(level, pos)) return;
        Wind wind = WindField.at(level, pos);
        if (wind.speed() < 1) return;
        Vec3 travel = new Vec3(wind.x(), 0, wind.z()).normalize()
            .scale(Math.clamp(3 + 0.28 * wind.speed(), 3, 8));
        GROUND.add(new GroundStreak(center, travel, now));
    }

    private record GroundStreak(Vec3 center, Vec3 travel, long start) {
        boolean draw(ClientLevel level, long now) {
            double age = (now - start) / 36.0;
            if (age < 0 || age >= 1) return false;
            Vec3 previous = null;
            for (int i = 0; i <= 6; i++) {
                double f = i / 6.0;
                double t = age - 0.5 + (f - 0.5) * 0.33;
                Vec3 point = center.add(travel.scale(t)).add(0, 0.065 * Math.sin(t * 15), 0);
                if (!open(level, BlockPos.containing(point))) return false;
                if (previous != null) {
                    int alpha = (int) (145 * Math.sin(age * Math.PI) * Math.pow(f, 0.65));
                    Gizmos.line(previous, point, (alpha << 24) | 0xe6f8ff, 1.45f);
                }
                previous = point;
            }
            return true;
        }
    }

    private static double offset(double scale) {
        return (RANDOM.nextDouble() * 2 - 1) * scale;
    }

    private static boolean open(ClientLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos)) return false;
        var chunk = level.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, false);
        return chunk != null && chunk.getBlockState(pos).isAir() && level.canSeeSky(pos);
    }

    private record Ribbon(Vec3 center, Wind wind, boolean spiral, long start, double phase) {
        boolean draw(ClientLevel level, Vec3 eye, long now, double visibility) {
            double age = (now - start) / 42.0;
            double distance = center.distanceTo(eye);
            if (age < 0 || age >= 1 || distance > 64) return false;
            double power = spiral ? wind.lift() / 0.048 : wind.highway();
            double fade = visibility * Math.sin(age * Math.PI) * Math.clamp((64 - distance) / 20, 0, 1)
                * (0.32 + 0.68 * power);
            double heading = Math.atan2(wind.z(), wind.x());
            double dx = Math.cos(heading), dz = Math.sin(heading);
            Vec3 previous = null;
            for (int i = 0; i <= 12; i++) {
                double f = i / 12.0;
                double progress = age - 0.5 + (f - 0.5) * 0.42;
                Vec3 point;
                if (spiral) {
                    double angle = phase + 7.5 * progress;
                    point = center.add(2.2 * Math.cos(angle), 14 * progress, 2.2 * Math.sin(angle));
                } else {
                    double travel = progress * Math.clamp(wind.speed() * 1.5, 14, 26);
                    double drift = 0.55 * Math.cos(phase + progress * 9);
                    point = center.add(dx * travel - dz * drift, 0.46 * Math.sin(phase + progress * 11),
                        dz * travel + dx * drift);
                }
                if (!open(level, BlockPos.containing(point))) {
                    previous = null;
                    continue;
                }
                if (previous != null) {
                    double taper = Math.sin((i - 0.5) * Math.PI / 12);
                    int alpha = (int) (225 * fade * taper);
                    int color = (alpha << 24) | (spiral ? 0xbafaff : 0xf6fcff);
                    Gizmos.line(previous, point, color, (float) (0.55 + 1.85 * taper));
                }
                previous = point;
            }
            return true;
        }
    }

    private static final class Tailwind extends AbstractTickableSoundInstance {
        private float target;

        Tailwind(float target) {
            super(SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, RandomSource.create());
            this.target = target;
            relative = true;
            looping = true;
            attenuation = SoundInstance.Attenuation.NONE;
            volume = 0.01f;
            pitch = 0.66f;
        }

        @Override
        public void tick() {
            volume += (target - volume) * 0.18f;
            pitch = 0.66f + volume * 0.42f;
            if (target <= 0.005f && volume < 0.01f) stop();
        }
    }
}
