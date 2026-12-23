package com.example.dynamicwind.client;

import com.example.dynamicwind.MustVeBeenTheWind;
import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;

/** North-up terrain and forecast raster. Only already-received chunks are sampled. */
public final class WindMap implements AutoCloseable {
    private static final Identifier ID = MustVeBeenTheWind.id("forecast_map");
    private static final int[] RAMP = {0xff4353ae, 0xff228de0, 0xff23cada, 0xff2bc884,
        0xff9edb55, 0xffffdf54, 0xffff8c35, 0xffed4050, 0xffc72d99};
    private static final int GRID = 5;
    private static final Color SHADOW = new Color(9, 28, 48, 212);
    private record Label(int x, int y, String speed) {}
    private final List<Label> labels = new ArrayList<>();
    private DynamicTexture texture;
    private BufferedImage raster;
    private int width, height, forecast, maximum = 16;
    private double zoom;

    int maximum() {
        return maximum;
    }
    private int[] terrain;
    private BlockPos origin;
    private long windTime, terrainTime;
    private boolean heat, flow, readings, contours, following;

    BlockPos renderedCenter() {
        return origin;
    }

    public static int color(double speed) {
        double step = Math.clamp(speed / 5, 0, RAMP.length - 1);
        int i = Math.min((int) step, RAMP.length - 2);
        return ARGB.srgbLerp((float) (step - i), RAMP[i], RAMP[i + 1]);
    }

    public void draw(GuiGraphicsExtractor draw, Font font, ClientLevel level, BlockPos center,
                     int left, int top, int w, int h, double blocksPerPixel, int seconds, WindSettings settings,
                     boolean followPlayer) {
        if (w < 1 || h < 1) return;
        var client = Minecraft.getInstance();
        if (texture == null || w != width || h != height) {
            close();
            width = w;
            height = h;
            texture = new DynamicTexture("Wind forecast", w, h, false);
            client.getTextureManager().register(ID, texture);
            raster = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            terrain = new int[w * h];
        }
        long time = level.getGameTime();
        boolean changed = heat != settings.mapColors || flow != settings.mapFlow
            || readings != settings.mapReadings || contours != settings.mapContours;
        // During flight, do not rasterize a whole new terrain image for every block crossed.
        // Keep small movements aligned to the cached image until the next sample.
        // Manual movement and the first frame after Center must never be swallowed by this cache.
        if (followPlayer && following && origin != null && zoom == blocksPerPixel && forecast == seconds && !changed
                && time >= windTime && time - windTime < 4
                && Math.abs(center.getY() - origin.getY()) < 4
                && Math.abs(center.getX() - origin.getX()) < 5 * zoom
                && Math.abs(center.getZ() - origin.getZ()) < 5 * zoom) {
            center = origin;
        }
        following = followPlayer;
        boolean moved = origin == null || origin.getX() != center.getX() || origin.getZ() != center.getZ()
            || zoom != blocksPerPixel;
        boolean refresh = moved || time < terrainTime || time - terrainTime >= 60;
        boolean update = refresh || changed || ((settings.mapColors || settings.mapFlow || settings.mapReadings
            || settings.mapContours) && (!center.equals(origin) || forecast != seconds || time - windTime >= 6));
        origin = center.immutable();
        zoom = blocksPerPixel;
        forecast = seconds;
        heat = settings.mapColors;
        flow = settings.mapFlow;
        contours = settings.mapContours;
        readings = settings.mapReadings;
        if (refresh) {
            terrainTime = time;
            readTerrain(level);
        }
        if (update) {
            windTime = time;
            paint(level);
        }
        draw.blit(RenderPipelines.GUI_TEXTURED, ID, left, top, 0f, 0f, w, h, w, h);
        var player = client.player;
        int px = player == null ? -20 : w / 2 + (int) Math.round((player.getX() - center.getX()) / zoom);
        int py = player == null ? -20 : h / 2 + (int) Math.round((player.getZ() - center.getZ()) / zoom);
        for (Label label : labels) {
            if (Math.abs(label.x - px) < 14 && Math.abs(label.y - py) < 11) continue;
            int x = left + label.x, y = top + label.y;
            int half = font.width(label.speed) / 2 + 2;
            draw.fill(x - half, y - 5, x + half, y + 5, 0xbd0b2338);
            draw.centeredText(font, label.speed, x, y - 4, 0xffffffff);
        }
        if (px >= 5 && py >= 5 && px < w - 5 && py < h - 5) {
            for (int r = 5; r >= 3; r--) {
                int tint = r == 5 ? 0xff0a2545 : r == 4 ? 0xffffffff : 0xff086cf6;
                for (int i = -r; i <= r; i++) {
                    int dx = (int) Math.sqrt(r * r - i * i);
                    draw.fill(left + px - dx, top + py + i, left + px + dx + 1, top + py + i + 1, tint);
                }
            }
        }
    }

    private BlockPos location(int x, int z) {
        return origin.offset((int) Math.round((x - width / 2) * zoom), 0,
            (int) Math.round((z - height / 2) * zoom));
    }

    private void readTerrain(ClientLevel level) {
        int[] lastHeight = new int[width];
        boolean[] lastWater = new boolean[width];
        var pos = new BlockPos.MutableBlockPos();
        for (int y = 0; y < height; y++) {
            int west = 0;
            boolean wet = false;
            for (int x = 0; x < width; x++) {
                int wx = origin.getX() + (int) Math.round((x - width / 2) * zoom);
                int wz = origin.getZ() + (int) Math.round((y - height / 2) * zoom);
                var chunk = level.getChunkSource().getChunk(wx >> 4, wz >> 4, ChunkStatus.FULL, false);
                int i = y * width + x;
                if (chunk == null) {
                    terrain[i] = (x + y) % 9 == 0 ? 0x00465970 : 0x00394c63;
                    continue;
                }
                int elevation = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz);
                pos.set(wx, elevation, wz);
                var surface = chunk.getBlockState(pos);
                MapColor material = surface.getMapColor(chunk, pos);
                boolean water = material == MapColor.WATER;
                int base = water ? 0xff266993 : material == MapColor.NONE ? 0xff8a9a94
                    : material.calculateARGBColor(MapColor.Brightness.HIGH);
                boolean northKnown = y > 0 && terrain[i - width] < 0;
                boolean westKnown = x > 0 && terrain[i - 1] < 0;
                int slope = (northKnown ? elevation - lastHeight[x] : 0) + (westKnown ? elevation - west : 0);
                float shade = Math.clamp(slope * 0.075f / Math.max(1f, (float) zoom), -0.42f, 0.28f);
                terrain[i] = ARGB.srgbLerp(Math.abs(shade), base, shade < 0 ? 0xff0a1c30 : 0xffffffff);
                if ((northKnown && lastWater[x] != water) || (westKnown && wet != water)) {
                    terrain[i] = 0xff10263d;
                }
                lastWater[x] = wet = water;
                lastHeight[x] = west = elevation;
            }
        }
    }

    private static double blend(double a, double b, double c, double d, double u, double v) {
        return (a + (b - a) * u) * (1 - v) + (c + (d - c) * u) * v;
    }

    private void paint(ClientLevel level) {
        labels.clear();
        int[] pixels = ((DataBufferInt) raster.getRaster().getDataBuffer()).getData();
        if (heat || flow || contours) {
            shade(level, pixels);
        } else {
            for (int i = 0; i < pixels.length; i++) pixels[i] = terrain[i] | 0xff000000;
        }
        if (readings) {
            Graphics2D g = raster.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                symbols(g, level);
            } finally {
                g.dispose();
            }
        }
        var image = texture.getPixels();
        for (int i = 0; i < pixels.length; i++) image.setPixel(i % width, i / width, pixels[i]);
        texture.upload();
    }

    private void shade(ClientLevel level, int[] pixels) {
        // Interpolate the forecast separately from the terrain to preserve fine shorelines.
        int stride = width / GRID + 2;
        Wind[] grid = new Wind[stride * (height / GRID + 2)];
        double fastest = 0;
        for (int i = 0; i < grid.length; i++) {
            grid[i] = WindField.forecast(level, location(i % stride * GRID, i / stride * GRID), forecast);
            fastest = Math.max(fastest, grid[i].speed());
        }
        maximum = Math.max(8, (int) Math.ceil(fastest / 8) * 8);
        int[] above = new int[width];
        for (int y = 0; y < height; y++) {
            int previous = 0;
            for (int x = 0; x < width; x++) {
                int j = y / GRID * stride + x / GRID;
                Wind a = grid[j], b = grid[j + 1], c = grid[j + stride], d = grid[j + stride + 1];
                double u = (x % GRID) / (double) GRID, v = (y % GRID) / (double) GRID;
                int i = y * width + x;
                int base = terrain[i] | 0xff000000;
                if (heat) {
                    double speed = blend(a.speed(), b.speed(), c.speed(), d.speed(), u, v);
                    float opacity = terrain[i] >= 0 ? 0.48f : base == 0xff10263d ? 0.25f : 0.71f;
                    base = ARGB.srgbLerp(opacity, base, color(40 * speed / maximum));
                }
                if (!contours) {
                    pixels[i] = base;
                    continue;
                }
                int region = blend(a.highway(), b.highway(), c.highway(), d.highway(), u, v) > 0.52 ? 1 : 0;
                if (blend(a.lift(), b.lift(), c.lift(), d.lift(), u, v) > 0.018) region |= 2;
                int edge = (x > 0 ? previous ^ region : 0) | (y > 0 ? above[x] ^ region : 0);
                if ((edge & 1) != 0 && (x + y) % 7 < 4) base = 0xfff9ffff;
                if ((edge & 2) != 0) base = 0xff9023ba;
                previous = above[x] = region;
                pixels[i] = base;
            }
        }
        if (!flow) return;
        Graphics2D g = raster.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            streamlines(g, grid, stride);
        } finally {
            g.dispose();
        }
    }

    private void streamlines(Graphics2D g, Wind[] grid, int stride) {
        // Stagger the seeds and fade both ends so the eye can follow the flow
        // between measurements without introducing another grid of symbols.
        g.setStroke(new BasicStroke(0.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int sy = 6; sy < height; sy += 17) {
            for (int sx = (sy * 7) % 46; sx < width; sx += 46) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    double x = sx, y = sy;
                    for (int i = 0; i < 9 && x >= 0 && x < width && y >= 0 && y < height; i++) {
                        int j = (int) y / GRID * stride + (int) x / GRID;
                        Wind a = grid[j], b = grid[j + 1], c = grid[j + stride], d = grid[j + stride + 1];
                        double u = (x % GRID) / GRID, v = (y % GRID) / GRID;
                        double dx = blend(a.x(), b.x(), c.x(), d.x(), u, v);
                        double dy = blend(a.z(), b.z(), c.z(), d.z(), u, v);
                        double speed = Math.hypot(dx, dy);
                        if (speed < 0.01) break;
                        double nextX = x + sign * 2.4 * dx / speed;
                        double nextY = y + sign * 2.4 * dy / speed;
                        g.setColor(new Color(255, 255, 255, (9 - i) * 12));
                        g.draw(new java.awt.geom.Line2D.Double(x, y, nextX, nextY));
                        x = nextX;
                        y = nextY;
                    }
                }
            }
        }
    }

    private void symbols(Graphics2D g, ClientLevel level) {
        int columns = Math.max(1, width / 42), rows = Math.max(1, height / 35);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                int x = (2 * col + 1) * width / (2 * columns);
                int y = (2 * row + 1) * height / (2 * rows) - 6;
                Wind wind = WindField.forecast(level, location(x, y), forecast);
                labels.add(new Label(x, y + 13, Long.toString(Math.round(wind.speed()))));
                if (wind.speed() < 0.1) continue;
                // Trace the local flow in both directions. The head marks the downstream end.
                Path2D path = new Path2D.Double();
                for (int sign = -1; sign <= 1; sign += 2) {
                    double px = x, py = y, angle = 0;
                    path.moveTo(x, y);
                    for (int i = 0; i < 4; i++) {
                        Wind local = WindField.forecast(level, location((int) px, (int) py), forecast);
                        angle = Math.atan2(local.z(), local.x());
                        px += sign * 2.1 * Math.cos(angle);
                        py += sign * 2.1 * Math.sin(angle);
                        path.lineTo(px, py);
                    }
                    if (sign > 0) {
                        path.lineTo(px - 5 * Math.cos(angle + 0.67), py - 5 * Math.sin(angle + 0.67));
                        path.moveTo(px, py);
                        path.lineTo(px - 5 * Math.cos(angle - 0.67), py - 5 * Math.sin(angle - 0.67));
                    }
                }
                g.setColor(SHADOW);
                g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(path);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.55f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(path);
            }
        }
    }

    @Override
    public void close() {
        if (texture != null) Minecraft.getInstance().getTextureManager().release(ID);
        texture = null;
        origin = null;
        raster = null;
        terrain = null;
    }
}
