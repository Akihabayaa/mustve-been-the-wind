package com.example.dynamicwind.client;

import com.example.dynamicwind.MustVeBeenTheWind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

final class WindAudio {
    private static final Channel WHISTLE = new Channel("wind.mountain", 1.27f);
    private static final Channel RUSTLE = new Channel("wind.forest", 0.96f);
    private static final Channel HOWL = new Channel("wind.storm", 0.74f);
    private static int countdown;

    private WindAudio() {}

    static void tick(Minecraft client) {
        var settings = WindSettings.INSTANCE;
        var level = client.level;
        var player = client.player;
        var manager = client.getSoundManager();
        if (!settings.windSounds || level == null || player == null || level.dimension() != Level.OVERWORLD) {
            WHISTLE.clear(manager);
            RUSTLE.clear(manager);
            HOWL.clear(manager);
            countdown = 0;
            return;
        }

        // Re-evaluate the surrounding terrain five times per second. Each sound fades every tick.
        if (client.isPaused() || --countdown > 0) return;
        countdown = 4;
        BlockPos pos = player.blockPosition();
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        var biome = level.getBiome(pos.atY(surface));
        boolean forest = biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE)
            || biome.is(BiomeTags.IS_TAIGA);
        float altitude = Math.clamp((surface - level.getSeaLevel() - 34) / 64f, 0f, 1f);
        float mountain = biome.is(BiomeTags.IS_MOUNTAIN) ? 1f : altitude;
        float proximity = Math.clamp(1f - (pos.getY() - surface) / 48f, 0f, 1f);
        double speed = WindField.at(level, pos).speed();
        int roof = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        // A closed room still hears muffled weather through its walls.
        boolean inside = roof > player.getEyeY();
        if (inside) speed = Math.max(speed, WindField.forecast(level, pos, 0).speed() * 0.5);
        float cover = inside ? gain(settings.indoorVolume) : 1f;
        float master = gain(settings.ambientVolume) * cover * (player.isUnderWater() ? 0.12f : 1f);
        float gust = Math.clamp((float) speed / 20f, 0f, 1f);
        float storm = Math.clamp(level.getThunderLevel(1) + 0.32f * level.getRainLevel(1), 0f, 1f);

        WHISTLE.update(manager, master * gain(settings.mountainVolume) * mountain * gust, gust);
        RUSTLE.update(manager, forest ? master * gain(settings.forestVolume) * proximity
            * Math.min(1f, gust * 2.4f) : 0f, gust);
        HOWL.update(manager, master * gain(settings.stormVolume) * storm * Math.min(1f, gust * 1.8f), gust);
    }

    private static float gain(int percent) {
        return Math.clamp(percent, 0, 100) / 100f;
    }

    private static final class Channel {
        final String event;
        final float pitch;
        Gust current;
        int cooldown;

        Channel(String event, float pitch) {
            this.event = event;
            this.pitch = pitch;
        }

        void clear(SoundManager manager) {
            if (current != null) manager.stop(current);
            current = null;
            cooldown = 0;
        }

        void update(SoundManager manager, float volume, float speed) {
            // Let each recorded gust finish naturally and choose another clip on the next play.
            if (current != null && (current.isStopped() || !manager.isActive(current))) current = null;
            if (cooldown > 0) cooldown--;
            if (current == null && volume > 0.004f && cooldown == 0) {
                current = new Gust(event, pitch);
                current.target = volume;
                manager.play(current);
                cooldown = 10; // Also bounds retries if Minecraft's ambient category is muted.
            }
            if (current != null) {
                current.target = volume;
                current.targetPitch = pitch * (0.9f + 0.2f * speed);
            }
        }
    }

    private static final class Gust extends AbstractTickableSoundInstance {
        float target;
        float targetPitch;

        Gust(String event, float initialPitch) {
            super(net.minecraft.sounds.SoundEvent.createVariableRangeEvent(MustVeBeenTheWind.id(event)),
                SoundSource.AMBIENT, RandomSource.create());
            relative = true;
            attenuation = SoundInstance.Attenuation.NONE;
            volume = 0.004f;
            pitch = targetPitch = initialPitch;
        }

        @Override
        public void tick() {
            volume += (target - volume) * 0.13f;
            pitch += (targetPitch - pitch) * 0.08f;
            if (target <= 0.004f && volume < 0.005f) stop();
        }
    }
}
