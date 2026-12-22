package com.example.dynamicwind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

final class Speedometer {
    private static Vec3 previous;
    private static double speed;
    private static String label;

    static void tick(Minecraft client) {
        var player = client.player;
        if (player == null || !WindSettings.INSTANCE.speedometer ||
                !(player.isFallFlying() || player.getAbilities().flying)) {
            previous = null;
            speed = 0;
            label = null;
            return;
        }
        if (client.isPaused()) return;
        Vec3 pos = player.position();
        double instant = previous == null ? player.getDeltaMovement().length() : previous.distanceTo(pos);
        if (instant > 20) instant = 0; // Ignore teleport jumps.
        speed += (instant * 20 - speed) * (previous == null ? 1 : 0.4);
        previous = pos;
        label = String.format(Locale.ROOT, "FLIGHT   %.1f b/s", speed);
    }

    static void draw(GuiGraphicsExtractor graphics, Minecraft client) {
        if (label == null || client.player == null || !WindSettings.INSTANCE.speedometer) return;
        int y = WindSettings.INSTANCE.hud ? 89 : 6;
        graphics.fill(6, y, 151, y + 23, 0xd0111c2b);
        graphics.fill(6, y, 8, y + 23, 0xffffce58);
        graphics.text(client.font, label, 14, y + 5, 0xffffe39e);
        graphics.fill(14, y + 17, 143, y + 19, 0xff314659);
        graphics.fill(14, y + 17, 14 + (int) Math.min(129, speed * 129 / 80), y + 19, 0xffffce58);
    }
}
