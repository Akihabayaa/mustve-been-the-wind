package com.example.dynamicwind.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

final class WindDebrisScreen extends Screen {
    private final Screen parent;

    WindDebrisScreen(Screen parent) {
        super(Component.literal("Leaves and swirls"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int y = height / 2 - 62;
        WindSettings s = WindSettings.INSTANCE;
        slider(y, "Tree leaf drift", s.leafInfluence, 100, v -> s.leafInfluence = v);
        slider(y + 24, "Flower petals", s.flowerPetals, 200, v -> s.flowerPetals = v);
        slider(y + 48, "Leaf swirls", s.litterSwirls, 200, v -> s.litterSwirls = v);
        slider(y + 72, "Beach sand swirls", s.sandSwirls, 200, v -> s.sandSwirls = v);
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
            .bounds(width / 2 - 112, y + 124, 224, 20).build());
    }

    private void slider(int y, String name, int initial, int max, IntConsumer changed) {
        addRenderableWidget(new AbstractSliderButton(width / 2 - 112, y, 224, 20,
                Component.empty(), (double) initial / max) {
            { updateMessage(); }
            private int percent() { return (int) Math.round(value * max / 5) * 5; }
            @Override protected void updateMessage() {
                setMessage(Component.literal(name + "   " + (percent() == 0 ? "OFF" : percent() + "%")));
            }
            @Override protected void applyValue() { changed.accept(percent()); }
        });
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        super.extractRenderState(g, x, y, delta);
        g.centeredText(font, title, width / 2, height / 2 - 84, 0xff89ede5);
        g.centeredText(font, "0% turns an effect off.", width / 2, height / 2 + 38, 0xffd0e3fa);
        g.centeredText(font, "Swirl sliders control how often they form.", width / 2, height / 2 + 49, 0xffd0e3fa);
    }
    @Override public void removed() { WindSettings.INSTANCE.save(); super.removed(); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
