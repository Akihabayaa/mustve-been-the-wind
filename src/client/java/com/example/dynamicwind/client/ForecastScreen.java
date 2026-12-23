package com.example.dynamicwind.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import java.util.Locale;

public final class ForecastScreen extends Screen {
    private static final String[] COMPASS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final int WHITE = 0xfff0f9ff, MUTED = 0xffabc3d9, MINT = 0xff74efda;
    private static final int LEFT = 7, TOP = 25;
    private final Screen parent;
    private final WindMap map = new WindMap();
    private int seconds, layer = -1, mapWidth, mapHeight;
    private double scale = 1;
    // Null means follow the player. A manual pan fixes the horizontal world position.
    private BlockPos pinned, dragOrigin;
    private double startX, startY;

    public ForecastScreen(Screen parent) {
        super(Component.literal("Wind forecast"));
        this.parent = parent;
    }

    private Button button(String text, int x, int w, Runnable click) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> click.run())
            .bounds(x, height - 25, w, 20).build());
    }

    @Override
    protected void init() {
        dragOrigin = null;
        mapWidth = width - 137;
        mapHeight = height - TOP - 49;
        if (layer == -1 && minecraft.level != null && minecraft.player != null) {
            layer = minecraft.player.getY() < minecraft.level.getSeaLevel() + 20 ? 1 : 0;
        }
        int x = LEFT;
        int buttonWidth = Math.min(54, (width - 210) / 3);
        for (int time : new int[]{0, 30, 60}) {
            button(time == 0 ? "Now" : "+" + time + "s", x, buttonWidth, () -> {
                seconds = time;
                rebuildWidgets();
            }).active = seconds != time;
            x += buttonWidth + 2;
        }
        button(layer == 0 ? "Player Y" : layer == 1 ? "Y 128" : "Y 192", x, 54, () -> {
            layer = (layer + 1) % 3;
            rebuildWidgets();
        });
        button("−", x + 56, 20, () -> zoom(1)).active = scale < 4;
        button("+", x + 78, 20, () -> zoom(-1)).active = scale > 0.5;
        button("Center", x + 100, 46, () -> {
            pinned = null;
            dragOrigin = null;
        });
        var settings = WindSettings.INSTANCE;
        addRenderableWidget(Button.builder(Component.literal(settings.mapColors ? "Show terrain" : "Show wind"), b -> {
            settings.mapColors = !settings.mapColors;
            settings.save();
            b.setMessage(Component.literal(settings.mapColors ? "Show terrain" : "Show wind"));
        }).bounds(width - 124, TOP + mapHeight - 21, 114, 20).build());
        button("Back", width - 48, 41, this::onClose);
    }

    private void zoom(int direction) {
        scale = Math.clamp(direction > 0 ? scale * 2 : scale / 2, 0.5, 4);
        rebuildWidgets();
    }

    private boolean inside(double x, double y) {
        return x >= LEFT && x < LEFT + mapWidth && y >= TOP && y < TOP + mapHeight;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (!inside(x, y) || dy == 0) return super.mouseScrolled(x, y, dx, dy);
        zoom(dy > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && inside(event.x(), event.y())
                && map.renderedCenter() != null) {
            dragOrigin = map.renderedCenter();
            startX = event.x();
            startY = event.y();
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    private boolean pan(MouseButtonEvent event) {
        if (dragOrigin == null || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        int dx = (int) Math.round((startX - event.x()) * scale);
        int dz = (int) Math.round((startY - event.y()) * scale);
        if (dx != 0 || dz != 0 || pinned != null) {
            pinned = dragOrigin.offset(dx, 0, dz);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return pan(event) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (pan(event)) {
            dragOrigin = null;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        var level = minecraft.level;
        var player = minecraft.player;
        if (level == null || player == null || level.dimension() != Level.OVERWORLD) {
            draw.centeredText(font, "Open the forecast in the Overworld.", width / 2, height / 2, WHITE);
            return;
        }
        int y = layer == 0 ? player.getBlockY() : layer == 1 ? 128 : 192;
        BlockPos target = pinned == null ? player.blockPosition() : pinned;
        var center = new BlockPos(target.getX(), y, target.getZ());
        int right = LEFT + mapWidth;
        // The widgets have already been submitted. Leave the layer toggle unobscured.
        int toggle = TOP + mapHeight - 21;
        draw.fill(3, 3, width - 3, toggle, 0xfa0d1d2c);
        draw.fill(3, toggle, right + 5, toggle + 20, 0xfa0d1d2c);
        draw.fill(3, toggle + 20, width - 3, height - 28, 0xfa0d1d2c);
        draw.text(font, "WIND   /   " + (seconds == 0 ? "NOW" : "+" + seconds + "s"), LEFT + 2, 10, MINT);
        draw.text(font, "N ↑", right - 22, 10, WHITE);
        draw.centeredText(font, Math.round(mapWidth * scale) + " blocks", LEFT + mapWidth / 2 + 10, 10, MUTED);
        draw.enableScissor(LEFT, TOP, right, TOP + mapHeight);
        var settings = WindSettings.INSTANCE;
        map.draw(draw, font, level, center, LEFT, TOP, mapWidth, mapHeight, scale, seconds, settings, pinned == null);
        draw.disableScissor();
        // Hover coordinates and new drags must match the terrain currently on screen.
        center = map.renderedCenter();
        if (center == null) return;
        boolean hover = inside(mouseX, mouseY);
        BlockPos pos = hover ? center.offset((int) Math.round((mouseX - LEFT - mapWidth / 2) * scale), 0,
            (int) Math.round((mouseY - TOP - mapHeight / 2) * scale)) : center;
        Wind wind = WindField.forecast(level, pos, seconds);
        var air = WindField.conditions(level, pos, seconds);
        int x = right + 8;
        draw.text(font, WindField.weather(level) + "   /   Y " + y, x, 10, MINT);
        draw.text(font, "X " + pos.getX(), x, TOP + 1, MUTED);
        draw.text(font, "Z " + pos.getZ(), x, TOP + 12, MUTED);
        String heading = COMPASS[(int) Math.round(wind.bearing() / 45) % 8];
        draw.text(font, String.format(Locale.ROOT, "%.1f b/s  %s %d°", wind.speed(), heading,
            Math.round(wind.bearing()) % 360), x, TOP + 29, WHITE);
        draw.text(font, String.format(Locale.ROOT, "Lift  %+.1f b/s²", wind.lift() * 400), x, TOP + 42, WHITE);
        draw.text(font, String.format(Locale.ROOT, "Air   %.1f°C", air.temperature()), x, TOP + 55, WHITE);
        draw.text(font, String.format(Locale.ROOT, "%.0f hPa", air.pressure()), x, TOP + 68, WHITE);
        draw.text(font, "Highway  " + Math.round(100 * wind.highway()) + "%", x, TOP + 81, WHITE);
        if (settings.mapContours) {
            draw.text(font, "– –   Highway", x, TOP + 102, WHITE);
            draw.text(font, "○     Updraft", x, TOP + 115, 0xffda9bff);
        }
        draw.text(font, "●     Player", x, TOP + 128, 0xff7ac6ff);
        if (mapHeight >= 178) draw.text(font, "Drag to pan", x, TOP + mapHeight - 35, MUTED);
        int bar = TOP + mapHeight + 4;
        if (!settings.mapColors) {
            draw.centeredText(font, "Drag to pan   /   Scroll to zoom", LEFT + mapWidth / 2, bar + 4, MUTED);
            return;
        }
        for (int i = 0; i < mapWidth; i++) {
            draw.fill(LEFT + i, bar, LEFT + i + 1, bar + 4, WindMap.color(40.0 * i / (mapWidth - 1)));
        }
        for (int v = 0; v <= 40; v += 5) {
            draw.centeredText(font, Integer.toString(v * map.maximum() / 40),
                LEFT + 5 + v * (mapWidth - 10) / 40, bar + 6, MUTED);
        }
        draw.text(font, "Speed in b/s", x, bar + 4, MUTED);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        map.close();
        super.removed();
    }
}
