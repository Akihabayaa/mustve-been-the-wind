package com.example.dynamicwind.client;

import com.example.dynamicwind.client.WeatherOptions.Effect;
import com.example.dynamicwind.client.WeatherOptions.Style;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

final class WeatherScreen extends Screen {
    private final Screen parent;
    private final WeatherOptions options = WeatherOptions.current();
    private String biome = WeatherOptions.ALL;
    private boolean storm, picking;
    private int page, left, top, span;

    WeatherScreen(Screen parent) {
        this(parent, false);
    }

    WeatherScreen(Screen parent, boolean storm) {
        super(Component.literal("Weather particles"));
        this.parent = parent;
        this.storm = storm;
    }

    private Button button(String text, int x, int y, int w, Runnable click) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> click.run())
            .bounds(left + x, top + y, w, 20).build());
    }

    private void select(String id) {
        biome = id;
        picking = false;
        rebuildWidgets();
    }

    private String name(String id, int maxWidth) {
        String text = id.equals(WeatherOptions.ALL) ? "All biomes" : id.startsWith("minecraft:")
            ? id.substring(10).replace('_', ' ') : id;
        return font.plainSubstrByWidth(text, maxWidth - 10);
    }

    @Override
    protected void init() {
        span = Math.min(364, width - 16);
        left = (width - span) / 2;
        top = height / 2 - 107;
        int half = span / 2 - 2;
        if (picking) {
            List<String> ids = new ArrayList<>();
            if (minecraft.level != null) {
                minecraft.level.registryAccess().lookupOrThrow(Registries.BIOME).keySet().stream()
                    .map(Object::toString).sorted().forEach(ids::add);
            }
            int pages = Math.max(1, (ids.size() + 11) / 12);
            page = Math.min(page, pages - 1);
            for (int i = 0; i < 12 && i + page * 12 < ids.size(); i++) {
                String id = ids.get(i + page * 12);
                var b = button(name(id, half), i % 2 * (half + 4), 21 + i / 2 * 23, half, () -> select(id));
                b.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(id)));
            }
            button("<", 0, 162, 46, () -> { page--; rebuildWidgets(); }).active = page > 0;
            button("Page " + (page + 1) + " / " + pages, 50, 162, span - 100, () -> {}).active = false;
            button(">", span - 46, 162, 46, () -> { page++; rebuildWidgets(); }).active = page + 1 < pages;
            button("Back", 0, 188, span, this::onClose);
            return;
        }

        button("All biomes", 0, 20, 76, () -> select(WeatherOptions.ALL));
        button("Here", 80, 20, 48, () -> select(minecraft.level.getBiome(minecraft.player.blockPosition())
            .getRegisteredName())).active = minecraft.player != null;
        var pick = button("Biome > " + name(biome, span - 182), 132, 20, span - 132,
            () -> { picking = true; rebuildWidgets(); });
        pick.active = minecraft.level != null;
        pick.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
            pick.active ? "Choose biome  /  " + biome : "Join a world to choose a biome")));
        button("Rain", 0, 44, half, () -> { storm = false; rebuildWidgets(); }).active = storm;
        button("Thunder", half + 4, 44, half, () -> { storm = true; rebuildWidgets(); }).active = !storm;

        int col = (span - 100) / 2;
        for (Effect effect : Effect.values()) {
            int y = 81 + effect.ordinal() * 23;
            Style style = options.get(biome, storm, effect);
            String mark = !biome.equals(WeatherOptions.ALL) && options.custom(biome, storm, effect) ? "* " : "";
            var toggle = button(mark + effect.label + (style.enabled() ? "  ON" : "  OFF"), 0, y, 92, () -> {
                Style current = options.get(biome, storm, effect);
                options.set(biome, storm, effect, new Style(!current.enabled(), current.density(), current.size()));
                rebuildWidgets();
            });
            toggle.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(switch (effect) {
                case RAIN -> "Angle drops downwind. Off restores vanilla rain.";
                case SNOW -> "Gently rotating snowflakes. Off restores vanilla snow.";
                case SAND -> "Windblown grains in dry biomes during this weather.";
                case SHRUB -> "Small shrubs rolling across dry ground.";
            })));
            slider(effect, toggle, true, 96, y, col);
            slider(effect, toggle, false, 100 + col, y, col);
        }
        button("Reset this page", 0, 188, half, () -> { options.reset(biome, storm); rebuildWidgets(); });
        button("Back", half + 4, 188, half, this::onClose);
    }

    private void slider(Effect effect, Button toggle, boolean density, int x, int y, int w) {
        Style s = options.get(biome, storm, effect);
        int start = density ? 0 : 25;
        int range = density ? 250 : 175;
        int percent = density ? s.density() : s.size();
        var slider = new AbstractSliderButton(left + x, top + y, w, 20, Component.empty(),
                (percent - start) / (double) range) {
            { updateMessage(); }
            private int percent() { return start + 5 * (int) Math.round(value * range / 5); }
            @Override
            protected void applyValue() {
                Style current = options.get(biome, storm, effect);
                options.set(biome, storm, effect, new Style(current.enabled(),
                    density ? percent() : current.density(), density ? current.size() : percent()));
                if (!biome.equals(WeatherOptions.ALL)) {
                    toggle.setMessage(Component.literal("* " + effect.label + "  ON"));
                }
            }
            @Override
            protected void updateMessage() {
                setMessage(Component.literal(percent() + "%"));
            }
        };
        slider.active = s.enabled();
        slider.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(density
            ? "How much appears during this weather. Use 0% to hide the effect."
            : effect == Effect.RAIN ? "Width of falling rain streaks." : "Size of each particle.")));
        addRenderableWidget(slider);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        draw.centeredText(font, picking ? "Choose biome" : "Weather particles  /  " + (storm ? "Thunder" : "Rain"),
            width / 2, top + 5, 0xff89ede5);
        if (picking) return;
        int col = (span - 100) / 2;
        draw.centeredText(font, "Effect", left + 46, top + 69, 0xffcfebff);
        draw.centeredText(font, "Density", left + 96 + col / 2, top + 69, 0xffcfebff);
        draw.centeredText(font, "Size", left + 100 + col + col / 2, top + 69, 0xffcfebff);
        draw.centeredText(font, biome.equals(WeatherOptions.ALL) ? "Off restores vanilla rain or snow. 0% hides it."
            : "* marks a custom setting for this biome.", width / 2, top + 175, 0xffb0c9df);
    }

    @Override
    public void onClose() {
        if (picking) { picking = false; rebuildWidgets(); }
        else minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        WindBiomes.save();
        super.removed();
    }
}
