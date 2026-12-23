package com.example.dynamicwind.client;

import com.example.dynamicwind.GameplayWind;
import com.example.dynamicwind.WindRule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class WindModelScreen extends Screen {
    private final Screen parent;

    WindModelScreen(Screen parent) {
        super(Component.literal("Natural wind"));
        this.parent = parent;
    }

    private Component label(WindRule rule, String name) {
        boolean enabled = GameplayWind.enabled(rule);
        return Component.literal(name + "   ").append(Component.literal(enabled ? "ON" : "OFF")
            .withColor(enabled ? 0x62ebae : 0xb7c4d2));
    }

    private void option(WindRule rule, String name, String note) {
        int col = Math.min(167, width / 2 - 12);
        int x = width / 2 + (rule.ordinal() % 2 == 0 ? -col - 3 : 3);
        int y = height / 2 - 73 + rule.ordinal() / 2 * 23;
        addRenderableWidget(Button.builder(label(rule, name), b -> {
            GameplayWind.toggle(rule);
            b.setMessage(label(rule, name));
        }).bounds(x, y, col, 20).build()).setTooltip(Tooltip.create(Component.literal(note)));
    }

    @Override protected void init() {
        option(WindRule.WEATHER, "Weather", "Rain and thunder turn and strengthen the wind.");
        option(WindRule.GUSTS, "Gusts", "Short fluctuations in regional wind speed.");
        option(WindRule.HIGHWAYS, "Highways", "Fast, winding lanes of air at altitude.");
        option(WindRule.THERMALS, "Thermals", "Patches of rising air aloft. Terrain and pressure can also cause lift.");
        option(WindRule.BIOMES, "Biome exposure", "Stronger winds over oceans and peaks, calmer air in forests.");
        option(WindRule.ALTITUDE, "Altitude", "Increase background wind speed with height.");
        option(WindRule.TERRAIN, "Terrain", "Bend wind around obstacles, lift it over slopes and shelter the far side.");
        option(WindRule.COASTS, "Coastal breezes", "Daily land and sea breezes. Requires terrain.");
        option(WindRule.TEMPERATURE, "Temperature", "Heating and nighttime cooling change wind mixing and thermal lift.");
        option(WindRule.PRESSURE, "Pressure", "Moving high and low pressure cells change flow and vertical motion.");
        option(WindRule.CORIOLIS, "Coriolis", "Deflect moving air according to latitude.");
        option(WindRule.BELTS, "Wind belts", "Prevailing easterlies and westerlies vary with latitude.");
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
            .bounds(width / 2 - 90, height / 2 + 83, 180, 20).build());
    }

    @Override public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        draw.centeredText(font, title, width / 2, height / 2 - 104, 0xff89ede5);
        draw.centeredText(font, "These rules apply across private worlds.", width / 2, height / 2 - 89, 0xffcfebff);
        draw.centeredText(font, "Manual wind overrides natural wind.", width / 2, height / 2 + 68, 0xffffce58);
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
