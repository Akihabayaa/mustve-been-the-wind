package com.example.dynamicwind.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

abstract class PlatformScreen extends Screen {
    PlatformScreen(Component title) { super(title); }

    abstract void drawWind(GuiGraphicsExtractor draw, int x, int y, float delta);

    @Override public final void extractRenderState(GuiGraphicsExtractor draw) {
        drawWind(draw, draw.mouseX(), draw.mouseY(), draw.deltaTracker().getGameTimeDeltaPartialTick(false));
    }

    final void drawWidgets(GuiGraphicsExtractor draw, int x, int y, float delta) {
        super.extractRenderState(draw);
    }
}
