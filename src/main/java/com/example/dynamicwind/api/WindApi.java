package com.example.dynamicwind.api;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Read-only wind queries for Fabric mods. Call on the level's owning thread. */
public final class WindApi {
    private WindApi() {}

    /**
     * Horizontal velocity in blocks/second (+X east, +Z south), signed vertical
     * acceleration in blocks/second² before glide scaling, and highway intensity [0,1].
     */
    public record Sample(double east, double south, double lift, double highway) {
        public double speed() {
            return Math.hypot(east, south);
        }

        /** Direction toward which the wind blows, clockwise from north. Calm returns zero. */
        public double bearing() {
            return speed() == 0 ? 0 : (Math.toDegrees(Math.atan2(east, -south)) + 360) % 360;
        }
    }

    /** Local wind at a block center including shelter. Unloaded columns return calm. */
    public static Sample local(Level level, BlockPos pos) {
        return snapshot(WindField.at(level, pos));
    }

    /** Exposed wind with current weather held constant. Unloaded columns use neutral terrain. */
    public static Sample forecast(Level level, BlockPos pos, int secondsAhead) {
        if (secondsAhead < 0 || secondsAhead > Integer.MAX_VALUE / 20) {
            throw new IllegalArgumentException("Expected a non-negative forecast within the tick range");
        }
        return snapshot(WindField.forecast(level, pos, secondsAhead));
    }

    private static Sample snapshot(Wind wind) {
        return new Sample(wind.x() * 10, wind.z() * 10, wind.lift() * 400, wind.highway());
    }
}
