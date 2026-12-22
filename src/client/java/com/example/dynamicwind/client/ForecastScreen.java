package com.example.dynamicwind.client;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** North-up, player-centred slice of the wind field. */
public final class ForecastScreen extends Screen {
    private static final int GRID = 13;
    private static final int STEP = 16;
    private static final int INK = 0xff102338;
    private static final int WHITE = 0xfff0f9ff;
    private static final int MUTED = 0xffabc3d9;
    private static final int MINT = 0xff74efda;
    private static final String[] COMPASS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private final Screen parent;
    private final Wind[] samples = new Wind[GRID * GRID];
    private int seconds, layer, left, top, cell, side;
    private int scale = 20;
    private BlockPos center;
    private long sampledAt = Long.MIN_VALUE;

    public ForecastScreen(Screen parent) {
        super(Component.literal("Wind forecast"));
        this.parent = parent;
        // A ground-level slice hides most air routes. Start at cruise height near the ground.
        var client = net.minecraft.client.Minecraft.getInstance();
        if (client.player != null && client.level != null
                && client.player.getY() < client.level.getSeaLevel() + 20) layer = 1;
    }

    @Override
    protected void init() {
        cell = Math.min(24, Math.min((width - 148) / GRID, (height - 66) / GRID));
        side = GRID * cell;
        left = (width - side - 134) / 2;
        top = (height - side) / 2 - 4;
        int bottom = top + side + 9;
        int buttonWidth = (side - 6) / 3;
        for (int i = 0; i < 3; i++) {
            int offset = i * 30;
            String name = i == 0 ? "Now" : "+" + offset + "s";
            var button = Button.builder(Component.literal(name), b -> {
                seconds = offset;
                center = null;
                rebuildWidgets();
            }).bounds(left + i * (buttonWidth + 3), bottom, buttonWidth, 20).build();
            button.active = seconds != offset;
            addRenderableWidget(button);
        }
        addRenderableWidget(Button.builder(layerLabel(), b -> {
            layer = (layer + 1) % 3;
            center = null;
            b.setMessage(layerLabel());
        }).bounds(left + side + 6, bottom, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
            .bounds(left + side + 85, bottom, 49, 20).build());
    }

    private Component layerLabel() {
        return Component.literal(layer == 0 ? "Player Y" : "Y " + (layer == 1 ? 128 : 192));
    }

    private BlockPos position(int col, int row) {
        return center.offset((col - GRID / 2) * STEP, 0, (row - GRID / 2) * STEP);
    }

    private void update(Level level, BlockPos player) {
        long time = level.getGameTime();
        int y = layer == 0 ? player.getY() : layer == 1 ? 128 : 192;
        BlockPos origin = new BlockPos(player.getX(), y, player.getZ());
        if (origin.equals(center) && time >= sampledAt && time - sampledAt < 5) return;
        sampledAt = time;
        center = origin;
        double fastest = 0;
        for (int row = 0; row < GRID; row++) {
            for (int col = 0; col < GRID; col++) {
                Wind sample = WindField.forecast(level, position(col, row), seconds);
                samples[row * GRID + col] = sample;
                fastest = Math.max(fastest, sample.speed());
            }
        }
        scale = Math.max(20, (int) Math.ceil(fastest / 10) * 10);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        Level level = minecraft.level;
        if (level == null || minecraft.player == null || level.dimension() != Level.OVERWORLD) {
            draw.centeredText(font, "Open the forecast in the Overworld.", width / 2, height / 2, WHITE);
            return;
        }
        update(level, minecraft.player.blockPosition());
        int right = left + side;
        int info = right + 12;
        draw.fill(left - 2, top - 22, right + 135, top + side + 2, 0xf0111d2e);
        draw.text(font, seconds == 0 ? "WIND   /   NOW" : "WIND   /   +" + seconds + "s",
            left + 4, top - 15, MINT);
        draw.text(font, "N ↑", right - 22, top - 15, WHITE);
        draw.text(font, WindField.weather(level), info, top - 15, WHITE);
        boolean hover = mouseX >= left && mouseX < right && mouseY >= top && mouseY < top + side;
        int col = hover ? (mouseX - left) / cell : GRID / 2;
        int row = hover ? (mouseY - top) / cell : GRID / 2;
        for (int r = 0; r < GRID; r++) {
            for (int c = 0; c < GRID; c++) {
                tile(draw, left + c * cell, top + r * cell, samples[r * GRID + c]);
            }
        }
        frame(draw, left + GRID / 2 * cell, top + GRID / 2 * cell, INK);
        frame(draw, left + col * cell, top + row * cell, WHITE);
        Wind wind = samples[row * GRID + col];
        BlockPos pos = position(col, row);
        int color = WindDebug.color(wind.speed() * 2 / scale);
        String direction = COMPASS[(int) Math.round(wind.bearing() / 45) % 8];
        draw.text(font, col == GRID / 2 && row == GRID / 2 ? "YOUR POSITION" : "MAP SAMPLE", info, top + 3, MUTED);
        draw.text(font, "X " + pos.getX() + "   Y " + pos.getY(), info, top + 15, WHITE);
        draw.text(font, "Z " + pos.getZ(), info, top + 26, WHITE);
        draw.text(font, String.format(Locale.ROOT, "%.1f b/s", wind.speed()), info, top + 41, color);
        draw.text(font, wind.speed() < 0.01 ? "Calm" : "Toward " + direction + "  " +
            Math.round(wind.bearing()) % 360 + "°", info, top + 53, WHITE);
        draw.text(font, String.format(Locale.ROOT, "Lift  +%.1f b/s²", wind.lift() * 400), info, top + 65, WHITE);
        draw.text(font, "Highway  " + Math.round(100 * wind.highway()) + "%", info, top + 77, WHITE);
        int base = top + side - 62;
        for (int i = 0; i < 116; i++) {
            draw.fill(info + i, base, info + i + 1, base + 4, WindDebug.color(i * 2.0 / 115));
        }
        draw.text(font, "0", info, base + 7, MUTED);
        draw.centeredText(font, Integer.toString(scale / 2), info + 58, base + 7, MUTED);
        String upper = scale + " b/s";
        draw.text(font, upper, info + 116 - font.width(upper), base + 7, MUTED);
        draw.fill(info, base + 23, info + 7, base + 25, WHITE);
        draw.text(font, "Highway", info + 11, base + 20, WHITE);
        draw.fill(info, base + 33, info + 4, base + 37, 0xffdc95ff);
        draw.text(font, "Updraft", info + 11, base + 31, WHITE);
        draw.text(font, "16 blocks per cell", info, base + 42, MUTED);
        draw.text(font, "Current weather held", info, base + 52, MUTED);
    }

    private void tile(GuiGraphicsExtractor draw, int x, int y, Wind wind) {
        draw.fill(x, y, x + cell, y + cell, WindDebug.color(wind.speed() * 2 / scale));
        if (wind.highway() >= 0.4) draw.fill(x + 2, y + 1, x + cell - 2, y + 3, WHITE);
        if (wind.lift() > 0.005) draw.fill(x + 1, y + cell - 4, x + 4, y + cell - 1, 0xff9a27cf);
        if (wind.speed() < 0.01) return;
        double angle = Math.atan2(wind.z(), wind.x());
        int radius = Math.max(3, cell / 4);
        int cx = x + cell / 2, cy = y + cell / 2;
        int dx = (int) Math.round(radius * Math.cos(angle));
        int dy = (int) Math.round(radius * Math.sin(angle));
        stroke(draw, cx - dx, cy - dy, cx + dx, cy + dy);
        for (int sign = -1; sign <= 1; sign += 2) {
            double a = angle + sign * 0.72;
            stroke(draw, cx + dx, cy + dy,
                cx + dx - (int) Math.round(radius * Math.cos(a)),
                cy + dy - (int) Math.round(radius * Math.sin(a)));
        }
    }

    private static void stroke(GuiGraphicsExtractor draw, int x, int y, int endX, int endY) {
        int steps = Math.max(Math.abs(endX - x), Math.abs(endY - y));
        for (int i = 0; i <= steps; i++) {
            int px = x + Math.round((endX - x) * i / (float) steps);
            int py = y + Math.round((endY - y) * i / (float) steps);
            draw.fill(px, py, px + 1, py + 1, INK);
        }
    }

    private void frame(GuiGraphicsExtractor draw, int x, int y, int color) {
        draw.fill(x, y, x + cell, y + 1, color);
        draw.fill(x, y + cell - 1, x + cell, y + cell, color);
        draw.fill(x, y, x + 1, y + cell, color);
        draw.fill(x + cell - 1, y, x + cell, y + cell, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
