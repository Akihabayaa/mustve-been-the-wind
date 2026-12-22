package com.example.dynamicwind.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class WindScreen extends Screen {
    private static final WindSettings SETTINGS = WindSettings.INSTANCE;
    private static final int WIDTH = 224;
    private final Screen parent;

    public WindScreen(Screen parent) {
        super(Component.literal("Must've Been the Wind"));
        this.parent = parent;
    }

    private static Component label(String name, boolean enabled) {
        return Component.literal(name + "   ").append(Component.literal(enabled ? "ON" : "OFF")
            .withColor(enabled ? 0x62ebae : 0xb7c4d2));
    }

    private void toggle(String name, int y, java.util.function.BooleanSupplier get, Runnable flip) {
        addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), button -> {
            flip.run();
            button.setMessage(label(name, get.getAsBoolean()));
        }).bounds((width - WIDTH) / 2, y, WIDTH, 20).build());
    }

    @Override
    protected void init() {
        int left = (width - WIDTH) / 2;
        int top = height / 2 - 99;
        toggle("Wind readout", top + 23, () -> SETTINGS.hud, () -> SETTINGS.hud = !SETTINGS.hud);
        toggle("Air block arrows", top + 47, () -> SETTINGS.arrows, () -> SETTINGS.arrows = !SETTINGS.arrows);
        addRenderableWidget(new AbstractSliderButton(left, top + 71, WIDTH, 20, Component.empty(),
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
        toggle("Local test cape", top + 123, () -> SETTINGS.testCape,
            () -> SETTINGS.testCape = !SETTINGS.testCape);
        addRenderableWidget(Button.builder(Component.literal("Wind controls"), button ->
            minecraft.gui.setScreen(new WindControls(this))).bounds(left, top + 149, 110, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Forecast"), button ->
            minecraft.gui.setScreen(new ForecastScreen(this))).bounds(left + 114, top + 149, 110, 20).build())
            .active = minecraft.level != null;
        addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
            .bounds(left, top + 174, WIDTH, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        int middle = width / 2;
        int top = height / 2 - 99;
        draw.centeredText(font, title, middle, top + 4, 0xff89ede5);
        for (int i = 0; i < WIDTH; i++) {
            int x = middle - WIDTH / 2 + i;
            draw.fill(x, top + 97, x + 1, top + 101, WindDebug.color(i * 2.0 / (WIDTH - 1)));
        }
        draw.text(font, "Light", middle - WIDTH / 2, top + 106, WindDebug.BLUE);
        draw.centeredText(font, "10 b/s", middle, top + 106, 0xffe6edf7);
        draw.text(font, "20+ b/s", middle + WIDTH / 2 - font.width("20+ b/s"), top + 106, WindDebug.RED);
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
