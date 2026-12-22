package com.example.dynamicwind.client;

import com.example.dynamicwind.GameplayWind;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class WindScreen extends Screen {
    private static final WindSettings SETTINGS = WindSettings.INSTANCE;
    private final Screen parent;
    private int left, right, top, column;

    public WindScreen(Screen parent) {
        super(Component.literal("Must've Been the Wind"));
        this.parent = parent;
    }

    private static Component label(String name, boolean enabled) {
        return Component.literal(name + "   ").append(Component.literal(enabled ? "ON" : "OFF")
            .withColor(enabled ? 0x62ebae : 0xb7c4d2));
    }

    private Button toggle(String name, int x, int row, BooleanSupplier get, Runnable flip) {
        return addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), button -> {
            flip.run();
            button.setMessage(label(name, get.getAsBoolean()));
        }).bounds(x, top + 36 + row * 23, column, 20).build());
    }

    private Button page(String name, int row, Supplier<Screen> open) {
        return addRenderableWidget(Button.builder(Component.literal(name), button ->
            minecraft.gui.setScreen(open.get())).bounds(right, top + 36 + row * 23, column, 20).build());
    }

    private boolean solo() {
        var server = minecraft.getSingleplayerServer();
        return server != null && !server.isPublished();
    }

    @Override
    protected void init() {
        column = Math.min(163, width / 2 - 12);
        left = width / 2 - column - 4;
        right = width / 2 + 4;
        top = height / 2 - 112;
        toggle("Speedometer", left, 0, () -> SETTINGS.speedometer, () -> SETTINGS.speedometer = !SETTINGS.speedometer);
        toggle("Wind readout", left, 1, () -> SETTINGS.hud, () -> SETTINGS.hud = !SETTINGS.hud);
        toggle("Air block arrows", left, 2, () -> SETTINGS.arrows, () -> SETTINGS.arrows = !SETTINGS.arrows);
        addRenderableWidget(new AbstractSliderButton(left, top + 105, column, 20, Component.empty(),
                (SETTINGS.radius - 1.0) / (WindSettings.MAX_RADIUS - 1)) {
            { updateMessage(); }
            @Override
            protected void updateMessage() {
                setMessage(Component.literal("Arrow radius   " + SETTINGS.radius
                    + (SETTINGS.radius == 1 ? " block" : " blocks")));
            }
            @Override
            protected void applyValue() {
                SETTINGS.radius = 1 + (int) Math.round(value * (WindSettings.MAX_RADIUS - 1));
            }
        });
        toggle("Local test cape", left, 4, () -> SETTINGS.testCape, () -> SETTINGS.testCape = !SETTINGS.testCape);
        page("Forecast", 0, () -> new ForecastScreen(this)).active = minecraft.level != null;
        page("Wind controls", 1, () -> new WindControls(this));
        page("Leaves and swirls", 2, () -> new WindDebrisScreen(this));
        page("Biomes and smoke", 3, () -> new WindBiomeScreen(this));
        page("Environmental audio", 4, () -> new WindAudioScreen(this));
        toggle("Projectile drift", left, 6, GameplayWind::projectiles,
            () -> GameplayWind.setProjectiles(!GameplayWind.projectiles())).active = solo();
        toggle("Wind-driven fire", right, 6, GameplayWind::fire,
            () -> GameplayWind.setFire(!GameplayWind.fire())).active = solo();
        addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
            .bounds(left, top + 198, column * 2 + 8, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        draw.centeredText(font, title, width / 2, top + 3, 0xff89ede5);
        draw.centeredText(font, "Flight and display", left + column / 2, top + 22, 0xffcfebff);
        draw.centeredText(font, "Weather and effects", right + column / 2, top + 22, 0xffcfebff);
        draw.centeredText(font, solo() ? "Solo worlds   /   Fire can spread farther downwind" :
            "Gameplay settings require a private solo world", width / 2, top + 157, 0xffffce58);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        SETTINGS.save();
        super.removed();
    }
}
