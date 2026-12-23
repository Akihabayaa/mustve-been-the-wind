package com.example.dynamicwind.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;

final class MapTexture implements AutoCloseable {
    private final Identifier id;
    private final DynamicTexture texture;

    MapTexture(Identifier id, int w, int h) {
        this.id = id;
        texture = new DynamicTexture("Wind forecast", w, h, false);
        Minecraft.getInstance().getTextureManager().register(id, texture);
    }

    NativeImage getPixels() { return texture.getPixels(); }
    void upload() { texture.upload(); }

    void draw(GuiGraphicsExtractor draw, int left, int top, int w, int h) {
        draw.blit(RenderPipelines.GUI_TEXTURED, id, left, top, 0f, 0f, w, h, w, h);
    }

    @Override public void close() {
        Minecraft.getInstance().getTextureManager().release(id);
    }
}
