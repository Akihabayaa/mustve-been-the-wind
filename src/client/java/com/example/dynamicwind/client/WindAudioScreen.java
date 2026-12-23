package com.example.dynamicwind.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

public final class WindAudioScreen extends Screen {
    private final Screen parent;

    public WindAudioScreen(Screen parent) {
        super(Component.literal("Environmental wind sounds"));
        this.parent = parent;
    }

    private static Component masterLabel() {
        return Component.literal("Environmental audio   " + (WindSettings.INSTANCE.windSounds ? "ON" : "OFF"));
    }

    @Override
    protected void init() {
        var settings = WindSettings.INSTANCE;
        int left = width / 2 - 112;
        int top = height / 2 - 105;
        addRenderableWidget(Button.builder(masterLabel(), button -> {
            settings.windSounds = !settings.windSounds;
            button.setMessage(masterLabel());
        }).bounds(left, top + 18, 224, 20).build()).setTooltip(net.minecraft.client.gui.components.Tooltip.create(
            Component.literal("Switch all ambient wind layers together. Flight audio is separate.")));
        slider(top + 42, "Overall volume", settings.ambientVolume, v -> settings.ambientVolume = v);
        slider(top + 65, "Mountain whistles", settings.mountainVolume, v -> settings.mountainVolume = v);
        slider(top + 88, "Forest rustle", settings.forestVolume, v -> settings.forestVolume = v);
        slider(top + 111, "Storm howl", settings.stormVolume, v -> settings.stormVolume = v);
        slider(top + 134, "Indoor volume", settings.indoorVolume, v -> settings.indoorVolume = v);
        addRenderableWidget(Button.builder(Component.literal("Back"), button -> onClose())
            .bounds(left, top + 188, 224, 20).build());
    }

    private void slider(int y, String label, int initial, IntConsumer changed) {
        addRenderableWidget(new AbstractSliderButton(width / 2 - 112, y, 224, 20,
                Component.empty(), Math.clamp(initial, 0, 100) / 100.0) {
            { updateMessage(); }

            @Override
            protected void updateMessage() {
                long percent = Math.round(value * 100);
                setMessage(Component.literal(label + "   " + (percent == 0 ? "OFF" : percent + "%")));
            }

            @Override
            protected void applyValue() {
                changed.accept((int) Math.round(value * 100));
            }
        }).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(switch (label) {
            case "Mountain whistles" -> "Wind whistling near high terrain and mountain biomes.";
            case "Forest rustle" -> "Leaf rustling near forest, taiga and jungle canopies.";
            case "Storm howl" -> "Wind rising with rain and thunder.";
            case "Indoor volume" -> "Percentage of outdoor wind volume heard under a roof.";
            default -> "Scales all three layers within Minecraft's Ambient channel.";
        })));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        int top = height / 2 - 105;
        draw.centeredText(font, title, width / 2, top + 3, 0xff89ede5);
        draw.centeredText(font, "Set any sound to 0% to mute it.", width / 2, top + 161, 0xffd0e3fa);
        draw.centeredText(font, "Uses Minecraft's Ambient volume.", width / 2, top + 173, 0xffb0c9df);
    }

    @Override
    public void removed() {
        WindSettings.INSTANCE.save();
        super.removed();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
