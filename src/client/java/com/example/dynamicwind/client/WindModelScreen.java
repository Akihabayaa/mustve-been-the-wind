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
    private final boolean structures;
    private int index;

    WindModelScreen(Screen parent) {
        this(parent, false);
    }

    WindModelScreen(Screen parent, boolean structures) {
        super(Component.literal(structures ? "Structures" : "Natural wind"));
        this.parent = parent;
        this.structures = structures;
    }

    private Component label(WindRule rule, String name) {
        boolean enabled = GameplayWind.enabled(rule);
        return Component.literal(name + "   ").append(Component.literal(enabled ? "ON" : "OFF")
            .withColor(enabled ? 0x62ebae : 0xb7c4d2));
    }

    private void option(WindRule rule, String name, String note) {
        int col = structures ? Math.min(240, width - 24) : Math.min(167, width / 2 - 12);
        int x = structures ? (width - col) / 2 : width / 2 + (index % 2 == 0 ? -col - 3 : 3);
        int y = height / 2 - 73 + (structures ? index : index / 2) * 23;
        index++;
        addRenderableWidget(Button.builder(label(rule, name), b -> {
            GameplayWind.toggle(rule);
            b.setMessage(label(rule, name));
        }).bounds(x, y, col, 20).build()).setTooltip(Tooltip.create(Component.literal(note)));
    }

    @Override protected void init() {
        index = 0;
        if (structures) {
            option(WindRule.SHELTER, "Wind shadows", "Walls and buildings slow the wind on their downwind side.");
            option(WindRule.PASSAGES, "Narrow passages", "Speed up wind flowing between nearby walls.");
            option(WindRule.OPENINGS, "Indoor drafts", "Let air enter through open doors and gaps such as unglazed windows.");
            option(WindRule.COURTYARDS, "Courtyard shelter", "Reduce wind in open spaces surrounded by walls.");
            option(WindRule.TUNNELS, "Tunnel flow", "Guide air along long covered passages through mountains.");
            option(WindRule.VORTICES, "Wake vortices", "Add small swirling currents behind obstacles.");
        } else {
            naturalOptions();
        }
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
            .bounds(width / 2 - 90, height / 2 + 83, 180, 20).build());
    }

    private void naturalOptions() {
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
    }

    @Override public void extractRenderState(GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
        super.extractRenderState(draw, mouseX, mouseY, delta);
        draw.centeredText(font, title, width / 2, height / 2 - 104, 0xff89ede5);
        draw.centeredText(font, "These rules apply across private worlds.", width / 2, height / 2 - 89, 0xffcfebff);
        draw.centeredText(font, structures ? "Structures also affect manual wind." : "Manual wind overrides natural wind.",
            width / 2, height / 2 + 68, 0xffffce58);
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
