package com.example.dynamicwind.client;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

final class WindDebug {
    private static final String[] DIRECTIONS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    static final int BLUE = 0xff54c9ff, GREEN = 0xff62ebae, GOLD = 0xffffce58, RED = 0xffff6351;
    private static final WindSettings SETTINGS = WindSettings.INSTANCE;

    // Normalized model strength 1.0 corresponds to 10 blocks/second on the debug scale.
    static int color(double strength) {
        float s = (float) Math.clamp(strength * 1.5, 0, 3);
        if (s < 1) return ARGB.srgbLerp(s, BLUE, GREEN);
        if (s < 2) return ARGB.srgbLerp(s - 1, GREEN, GOLD);
        return ARGB.srgbLerp(s - 2, GOLD, RED);
    }

    static void arrows(Minecraft client) {
        var level = client.level;
        if (!SETTINGS.arrows || client.player == null || level == null) return;
        BlockPos origin = client.player.blockPosition();
        int r = SETTINGS.radius;
        var pos = new BlockPos.MutableBlockPos();
        for (int y = -r; y <= r; y++) {
            for (int z = -r; z <= r; z++) {
                for (int x = -r; x <= r; x++) {
                    if (x*x + y*y + z*z > r*r) continue;
                    pos.setWithOffset(origin, x, y, z);
                    if (level.isOutsideBuildHeight(pos)) continue;
                    var chunk = level.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4,
                        ChunkStatus.FULL, false);
                    if (chunk == null || !chunk.getBlockState(pos).isAir()) continue;
                    Wind wind = WindField.at(level, pos);
                    if (wind == Wind.CALM) continue;
                    double strength = Math.hypot(wind.x(), wind.z());
                    Vec3 center = Vec3.atCenterOf(pos);
                    Vec3 half = new Vec3(wind.x(), wind.lift() / 0.048, wind.z())
                        .normalize().scale(Math.min(0.45, 0.19 + 0.09 * strength));
                    Gizmos.arrow(center.subtract(half), center.add(half), color(strength), 1.8f);
                }
            }
        }
    }

    // Fabric on 26.3 supplies the delta tracker as a second argument.
    static void hud(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        hud(graphics);
    }

    static void hud(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        Speedometer.draw(graphics, client);
        var player = client.player;
        if (!SETTINGS.hud || player == null || client.level == null) return;
        Wind wind = WindField.at(player, 0);
        var air = WindField.conditions(client.level, player.blockPosition(), 0);
        double speed = Math.hypot(wind.x(), wind.z());
        double bearing = wind.bearing();
        String toward = DIRECTIONS[(int) Math.round(bearing / 45) % 8];
        Vec3 motion = player.getDeltaMovement();
        double bonus = com.example.dynamicwind.GameplayWind.flight() ? wind.speedFactor(motion.x, motion.z) - 1 : 0;
        String[] lines = {
            speed == 0 ? "WIND   Calm" : String.format(Locale.ROOT, "WIND   %.1f b/s  %s  %03d°",
                speed * 10, toward, Math.round(bearing) % 360),
            WindField.weather(client.level) + "   Highway " + Math.round(100 * wind.highway()) + "%",
            String.format(Locale.ROOT, "Lift      %+.2f b/s²", wind.lift() * 400),
            String.format(Locale.ROOT, "Air   %.1f°C   %.0f hPa", air.temperature(), air.pressure()),
            String.format(Locale.ROOT, "Altitude   Y %d", player.getBlockY()),
            player.isFallFlying() ? String.format(Locale.ROOT, "Glide     %+.2f%% / tick", bonus * 100)
                : "Glide      Inactive"
        };
        graphics.fill(6, 6, 151, 86, 0xd0111c2b);
        graphics.fill(6, 6, 8, 86, color(speed));
        for (int i = 0; i < lines.length; i++) {
            graphics.text(client.font, lines[i], 14, 12 + i * 12, i == 0 ? color(speed) : 0xffe6edf7);
        }
    }
}
