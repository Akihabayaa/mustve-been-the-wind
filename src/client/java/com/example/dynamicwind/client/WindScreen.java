package com.example.dynamicwind.client;

import com.example.dynamicwind.GameplayWind;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

public final class WindScreen extends Screen {
    private enum Page {
        DISPLAY("Display", "Instruments and visual guides"),
        GAME("Gameplay", "Private worlds and server rules"),
        BLOCKS("Blocks & cloth", "Movement strength   /   0% turns off"),
        PLANTS("Vegetation", "Movement strength   /   0% turns off"),
        PARTICLES("Particles", "Drift and spawn rates   /   0% turns off"),
        WEATHER("Weather", "Rain, snow and sandstorms"),
        AUDIO("Sound", "Flight and environmental audio"),
        MAP("Forecast", "Choose layers on the wind map"),
        TEST("Testing", "Diagnostics and manual wind");

        final String name, note;
        Page(String name, String note) { this.name = name; this.note = note; }
    }

    private final Screen parent;
    private final WindSettings s = WindSettings.INSTANCE;
    private Page page = Page.DISPLAY;
    private int x, top, span, side, row;

    public WindScreen(Screen parent) {
        super(Component.literal("Must've Been the Wind"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int total = Math.min(380, width - 18);
        side = Math.min(112, total / 3);
        top = (height - 224) / 2;
        span = total - side - 12;
        x = (width - total) / 2 + side + 12;
        row = 0;
        for (Page tab : Page.values()) {
            var button = Button.builder(Component.literal(tab.name), b -> {
                page = tab;
                rebuildWidgets();
            }).bounds(x - side - 12, top + 23 + tab.ordinal() * 22, side, 20).build();
            button.active = page != tab;
            addRenderableWidget(button);
        }
        switch (page) {
            case DISPLAY -> {
                toggle("Flight speed", () -> s.speedometer, () -> s.speedometer = !s.speedometer,
                    "Shows 3D speed in blocks per second during Elytra or Creative flight.");
                toggle("Wind readout", () -> s.hud, () -> s.hud = !s.hud,
                    "Shows wind, temperature, pressure, lift and glide bonus. J also switches it.");
                toggle("Air streaks", () -> s.streaks, () -> s.streaks = !s.streaks,
                    "Master switch for ground streaks and sky ribbons.");
                toggle("Ground streaks", () -> s.groundStreaks, () -> s.groundStreaks = !s.groundStreaks,
                    "Short lines near the ground show wind direction. Requires air streaks.");
                toggle("Wind highways", () -> s.highways, () -> s.highways = !s.highways,
                    "White ribbons reveal fast air routes. Requires air streaks.");
                toggle("Updraft spirals", () -> s.spirals, () -> s.spirals = !s.spirals,
                    "Cyan spirals mark rising air. Requires air streaks.");
            }
            case GAME -> {
                var server = minecraft.getSingleplayerServer();
                boolean edit = server != null && !server.isPublished();
                toggle("Elytra speed", GameplayWind::flight, () -> GameplayWind.setFlight(!GameplayWind.flight()),
                    "Tailwinds accelerate glides and headwinds slow them down.").active = edit;
                toggle("Elytra lift", GameplayWind::uplift, () -> GameplayWind.setUplift(!GameplayWind.uplift()),
                    "Rising air supports moving wings. Includes terrain downdrafts.").active = edit;
                toggle("Dropped items", GameplayWind::items, () -> GameplayWind.setItems(!GameplayWind.items()),
                    "Exposed drops drift sideways in the air. Gravity and grounded items stay unchanged.").active = edit;
                toggle("Projectile drift", GameplayWind::projectiles, () -> GameplayWind.setProjectiles(!GameplayWind.projectiles()),
                    "Adds drift to arrows, tridents and thrown items in open air.").active = edit;
                toggle("Wind-driven fire", GameplayWind::fire, () -> GameplayWind.setFire(!GameplayWind.fire()),
                    "Fire may spread up to three blocks downwind. Flammable builds are at risk.").active = edit;
                int y = next(), half = (span - 4) / 2;
                link("Natural wind", () -> new WindModelScreen(this), "Change terrain, weather and atmospheric effects.",
                    x, y, half).active = edit;
                link("Structures", () -> new WindModelScreen(this, true), "Change shelter, drafts and local airflow around blocks.",
                    x + half + 4, y, half).active = edit;
            }
            case BLOCKS -> {
                amount("Hanging lanterns", s.lantern, v -> s.lantern = v, "Hanging lanterns pivot from their chain in strong wind.");
                amount("Hanging signs", s.sign, v -> s.sign = v, "Boards and their text swing together in gusts.");
                amount("Banners", s.banner, v -> s.banner = v, "Adds wind pressure to standing and wall banners.");
                amount("Capes", s.cape, v -> s.cape = v, "Adds lean and flutter to visible capes. Preview one in Testing.");
            }
            case PLANTS -> {
                amount("Crops", s.crops, v -> s.crops = v, "Bends crop tips with the wind while keeping roots fixed.");
                amount("Grass and ferns", s.grass, v -> s.grass = v, "Moves grass and ferns, including both halves of tall plants.");
                amount("Vines", s.vines, v -> s.vines = v, "Lets vines and cave vines sway from their supports.");
                amount("Field waves", s.waves, v -> s.waves = v, "Adds travelling waves to enabled plants. At zero they still flutter individually.");
            }
            case PARTICLES -> {
                slider("Tree leaf drift", s.leafInfluence, 0, 100, v -> s.leafInfluence = v,
                    "How closely vanilla falling leaves follow the wind.");
                amount("Flower petals", s.flowerPetals, v -> s.flowerPetals = v, "How often wildflowers and pink petals shed petals in gusts.");
                amount("Leaf swirls", s.litterSwirls, v -> s.litterSwirls = v, "Forms near leaf litter and ends when the source block is removed.");
                amount("Beach swirls", s.sandSwirls, v -> s.sandSwirls = v, "How often sand swirls form along beaches and shorelines.");
                amount("Dust devils", s.dustDevils, v -> s.dustDevils = v, "Hot daytime vortices over inland desert sand and badlands terracotta.");
                link("Biome particles & smoke", () -> new WindBiomeScreen(this), "Ambient particle rates and campfire smoke.");
            }
            case WEATHER -> {
                link("Rain settings", () -> new WeatherScreen(this), "Set rain, snow, sand and shrubs during ordinary rain.");
                link("Thunderstorm settings", () -> new WeatherScreen(this, true), "Set heavier precipitation and blowing sand during thunder.");
            }
            case AUDIO -> {
                toggle("Flight audio", () -> s.sound, () -> s.sound = !s.sound, "Play a rush of air while gliding downwind.");
                slider("Flight volume", s.flightVolume, 0, 100, v -> s.flightVolume = v, "Tailwind sound level within Minecraft's Players channel.");
                link("Environmental audio", () -> new WindAudioScreen(this), "Control mountains, forest rustle, storm howls and indoor volume.");
            }
            case MAP -> {
                link("Open forecast", () -> new ForecastScreen(this), "M also opens the map. Drag to pan and scroll to zoom.").active = minecraft.level != null;
                toggle("Speed colors", () -> s.mapColors, () -> s.mapColors = !s.mapColors, "Tint the terrain by horizontal wind speed.");
                toggle("Flow lines", () -> s.mapFlow, () -> s.mapFlow = !s.mapFlow, "Trace the direction of airflow across the terrain.");
                toggle("Local readings", () -> s.mapReadings, () -> s.mapReadings = !s.mapReadings, "Show sampled speeds and directional arrows.");
                toggle("Contours", () -> s.mapContours, () -> s.mapContours = !s.mapContours, "Outline highways and lifting air.");
            }
            case TEST -> {
                link("Wind controls", () -> new WindControls(this), "Choose a wind mode, speed and compass heading in a private world.");
                toggle("Air block arrows", () -> s.arrows, () -> s.arrows = !s.arrows, "Show local wind speed and direction in nearby air blocks.");
                slider("Arrow radius", s.radius, 1, WindSettings.MAX_RADIUS, v -> s.radius = v, "Large radii draw more arrows and cost more to render.");
                toggle("Local test cape", () -> s.testCape, () -> s.testCape = !s.testCape, "Preview a cape in third person. Remove your Elytra first.");
                toggle("Wind readout", () -> s.hud, () -> s.hud = !s.hud, "See local flight and weather measurements.");
            }
        }
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
            .bounds(x, top + 199, span, 20).build());
    }

    private int next() { return top + 46 + row++ * 23; }

    private void amount(String title, int value, IntConsumer change, String hint) {
        slider(title, value, 0, 200, change, hint);
    }

    private void slider(String title, int initial, int min, int max, IntConsumer change, String hint) {
        var slider = new AbstractSliderButton(x, next(), span, 20, Component.empty(),
                (Math.clamp(initial, min, max) - min) / (double) (max - min)) {
            { updateMessage(); }
            private int number() {
                int step = min == 0 ? 5 : 1;
                return min + step * (int) Math.round(value * (max - min) / step);
            }
            @Override protected void updateMessage() {
                int n = number();
                setMessage(Component.literal(title + "   " + (n == 0 ? "OFF" : n + (min == 0 ? "%" : " blocks"))));
            }
            @Override protected void applyValue() { change.accept(number()); }
        };
        slider.setTooltip(Tooltip.create(Component.literal(hint)));
        addRenderableWidget(slider);
    }

    private Button toggle(String name, BooleanSupplier get, Runnable change, String hint) {
        Supplier<Component> text = () -> Component.literal(name + "   ").append(Component.literal(
            get.getAsBoolean() ? "ON" : "OFF").withColor(get.getAsBoolean() ? 0x62ebae : 0xb7c4d2));
        var button = Button.builder(text.get(), b -> {
            change.run();
            b.setMessage(text.get());
        }).bounds(x, next(), span, 20).build();
        button.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(button);
    }

    private Button link(String label, Supplier<Screen> open, String hint) {
        return link(label, open, hint, x, next(), span);
    }

    private Button link(String label, Supplier<Screen> open, String hint, int left, int y, int width) {
        var button = Button.builder(Component.literal(label + "  >"), b -> minecraft.gui.setScreen(open.get()))
            .bounds(left, y, width, 20).build();
        button.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(button);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        int left = x - side - 12;
        draw.fill(left - 5, top - 2, x + span + 5, top + 224, 0xd0111c2b);
        int selected = top + 23 + page.ordinal() * 22;
        draw.fill(left - 3, selected, left, selected + 20, 0xff70ead5);
        super.extractRenderState(draw, mouseX, mouseY, delta);
        draw.centeredText(font, title, width / 2, top + 6, 0xff89ede5);
        draw.centeredText(font, page.note, x + span / 2, top + 28, 0xffcfebff);
        String note = switch (page) {
            case GAME -> minecraft.getSingleplayerServer() != null && !minecraft.getSingleplayerServer().isPublished()
                ? "Fire can spread farther downwind." : "Edit in a private solo world.";
            case WEATHER -> "Choose Rain or Thunder per biome.";
            case PLANTS -> "Shader packs may control plant motion.";
            default -> "Hover over a setting for help.";
        };
        draw.centeredText(font, note, x + span / 2, top + 186, page == Page.GAME ? 0xffffce58 : 0xffb0c9df);
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public void removed() { s.save(); super.removed(); }
}
