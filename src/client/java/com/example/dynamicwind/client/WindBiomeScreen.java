package com.example.dynamicwind.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class WindBiomeScreen extends Screen {
    private final Screen parent;

    public WindBiomeScreen(Screen parent) {
        super(Component.literal("Biome particles"));
        this.parent = parent;
    }

    private Component smokeLabel() {
        return Component.literal("Campfire smoke drift   " + (WindBiomes.smokeEnabled() ? "ON" : "OFF"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 112;
        int top = height / 2 - 104;
        for (WindBiomes.Effect type : WindBiomes.Effect.values()) {
            addRenderableWidget(new AbstractSliderButton(left, top + 32 + 23 * type.ordinal(), 224, 20,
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
        addRenderableWidget(Button.builder(smokeLabel(), button -> {
            WindBiomes.SETTINGS.smoke = !WindBiomes.SETTINGS.smoke;
            button.setMessage(smokeLabel());
        }).bounds(left, top + 150, 224, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset"), button -> {
            WindBiomes.SETTINGS.density.clear();
            WindBiomes.SETTINGS.smoke = true;
            rebuildWidgets();
        }).bounds(left, top + 180, 110, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), button -> onClose())
            .bounds(left + 114, top + 180, 110, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        draw.centeredText(font, title, width / 2, height / 2 - 101, 0xff89ede5);
        draw.centeredText(font, "Set density to 0% to turn an effect off.", width / 2, height / 2 - 88, 0xffb0c9df);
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
