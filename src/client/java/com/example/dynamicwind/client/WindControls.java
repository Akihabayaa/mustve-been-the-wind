package com.example.dynamicwind.client;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class WindControls extends Screen {
    private static final String[] MODES = {"Natural", "Steady", "Highway", "Updraft"};
    private static final String[] COMPASS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static int mode, speed = 15, bearing = 90;
    private final Screen parent;

    WindControls(Screen parent) {
        super(Component.literal("Wind controls"));
        this.parent = parent;
    }

    private static boolean allowed(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        return server != null && !server.isPublished() && mc.level != null;
    }

    static void checkSession(Minecraft mc) {
        if (mode != 0 && !allowed(mc)) select(0);
    }

    static void select(int next) {
        mode = next;
        WindField.setOverride(mode == 0 ? null : Wind.forced(speed, bearing, mode == 2, mode == 3));
    }

    private Button button(String text, int x, int y, int width, Runnable action) {
        var control = addRenderableWidget(Button.builder(Component.literal(text), button -> action.run())
            .bounds(x, y, width, 20).build());
        String note = switch (text) {
            case "Natural" -> "Restore the changing wind field.";
            case "Steady" -> "Lock the incoming wind until you leave the world. Nearby structures can still redirect or slow it.";
            case "Highway" -> "Test flying along a fast air route.";
            case "Updraft" -> "Test maximum rising air. A moving Elytra is required.";
            case "Tailwind" -> "Point wind in the direction you are facing.";
            case "Headwind" -> "Point wind toward you from ahead.";
            case "Back" -> "Return to settings without resetting this test.";
            default -> text.startsWith("Air") ? "Switch ground and sky wind markers together."
                : "Play a rush of air while flying downwind.";
        };
        control.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(note)));
        return control;
    }

    @Override
    protected void init() {
        int left = width / 2 - 112;
        int top = height / 2 - 102;
        WindSettings settings = WindSettings.INSTANCE;
        button("Air streaks  " + (settings.streaks ? "ON" : "OFF"), left, top + 20, 110, () -> {
            settings.streaks = !settings.streaks;
            rebuildWidgets();
        });
        button("Flight audio  " + (settings.sound ? "ON" : "OFF"), left + 114, top + 20, 110, () -> {
            settings.sound = !settings.sound;
            rebuildWidgets();
        });
        boolean enabled = allowed(minecraft);
        for (int i = 0; i < MODES.length; i++) {
            int index = i;
            button(MODES[i], left + 57 * i, top + 65, 53, () -> {
                select(index);
                rebuildWidgets();
            }).active = enabled && mode != i;
        }
        for (int i = 0; i < 2; i++) {
            boolean direction = i == 1;
            int max = direction ? 359 : 40;
            var slider = new AbstractSliderButton(left, top + 90 + 24 * i, 224, 20, Component.empty(),
                    (double) (direction ? bearing : speed) / max) {
                { updateMessage(); }

                @Override
                protected void updateMessage() {
                    setMessage(Component.literal(direction ? "Toward  " + bearing + "°  "
                        + COMPASS[(int) Math.round(bearing / 45.0) % 8] : "Wind speed  " + speed + " b/s"));
                }

                @Override
                protected void applyValue() {
                    int number = (int) Math.round(value * max);
                    if (direction) bearing = number;
                    else speed = number;
                    select(mode);
                }
            };
            slider.active = enabled && mode != 0;
            slider.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(direction
                ? "Direction of travel. North is 0 degrees and east is 90." : "Incoming speed in blocks per second before local shelter and channeling.")));
            addRenderableWidget(slider);
        }
        if (enabled && mode != 0) {
            button("Tailwind", left, top + 139, 110, () -> align(180));
            button("Headwind", left + 114, top + 139, 110, () -> align(0));
        }
        button("Back", left, top + 180, 224, this::onClose);
    }

    private void align(int offset) {
        if (minecraft.player == null) return;
        bearing = Math.floorMod(Math.round(minecraft.player.getYRot()) + offset, 360);
        select(mode);
        rebuildWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor draw, int x, int y, float delta) {
        super.extractRenderState(draw, x, y, delta);
        int top = height / 2 - 102;
        draw.centeredText(font, title, width / 2, top + 3, 0xff89ede5);
        draw.centeredText(font, "Test mode   /   " + MODES[mode], width / 2, top + 50, 0xffffce58);
        String hint = !allowed(minecraft) ? "Testing requires a private solo world."
            : mode == 0 ? "Choose a test mode to unlock sliders." : "Presets use your current facing direction.";
        draw.centeredText(font, hint, width / 2, top + 165, 0xffd0e3fa);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        WindSettings.INSTANCE.save();
        super.removed();
    }
}
