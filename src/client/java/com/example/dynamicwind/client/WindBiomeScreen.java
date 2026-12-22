package com.example.dynamicwind.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

public final class WindBiomeScreen extends Screen {
    private final Screen parent;

    public WindBiomeScreen(Screen parent) {
        super(Component.literal("Biome particles and weather"));
        this.parent = parent;
    }

    private void toggle(String name, int row, BooleanSupplier get, Runnable flip) {
        var button = Button.builder(label(name, get), b -> {
            flip.run();
            b.setMessage(label(name, get));
        }).bounds(width / 2 + 4, height / 2 - 60 + row * 23, column(), 20).build();
        addRenderableWidget(button);
    }

    private Component label(String name, BooleanSupplier get) {
        return Component.literal(name + "   " + (get.getAsBoolean() ? "ON" : "OFF"));
    }

    private int column() {
        return Math.min(163, width / 2 - 12);
    }

    @Override
    protected void init() {
        int left = width / 2 - column() - 4;
        int top = height / 2 - 92;
        for (WindBiomes.Effect type : WindBiomes.Effect.values()) {
            addRenderableWidget(new AbstractSliderButton(left, top + 32 + 23 * type.ordinal(), column(), 20,
                    Component.empty(), WindBiomes.SETTINGS.density(type) / 200.0) {
                { updateMessage(); }

                @Override
                protected void applyValue() {
                    WindBiomes.SETTINGS.density.put(type, (int) Math.round(value * 40) * 5);
                }

                @Override
                protected void updateMessage() {
                    int percent = WindBiomes.SETTINGS.density(type);
                    setMessage(Component.literal(type.label + "   " + (percent == 0 ? "OFF" : percent + "%")));
                }
            });
        }
        var settings = WindBiomes.SETTINGS;
        toggle("Angled rain", 0, () -> settings.rain, () -> settings.rain = !settings.rain);
        toggle("Soft snowfall", 1, () -> settings.snowfall, () -> settings.snowfall = !settings.snowfall);
        toggle("Sandstorms", 2, () -> settings.sandstorms, () -> settings.sandstorms = !settings.sandstorms);
        toggle("Campfire smoke", 3, () -> settings.smoke, () -> settings.smoke = !settings.smoke);
        addRenderableWidget(Button.builder(Component.literal("Reset"), button -> {
            WindBiomes.SETTINGS.density.clear();
            settings.smoke = settings.rain = settings.snowfall = settings.sandstorms = true;
            rebuildWidgets();
        }).bounds(left, top + 156, column(), 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), button -> onClose())
            .bounds(width / 2 + 4, top + 156, column(), 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        draw.centeredText(font, title, width / 2, height / 2 - 89, 0xff89ede5);
        draw.centeredText(font, "0% turns off each ambient particle effect.", width / 2, height / 2 - 76, 0xffb0c9df);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        WindBiomes.save();
        super.removed();
    }
}
