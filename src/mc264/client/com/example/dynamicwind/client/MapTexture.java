package com.example.dynamicwind.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.TextureResources;

final class MapTexture implements AutoCloseable {
    private final NativeImage image;
    private final TextureResources resources;

    MapTexture(Identifier id, int w, int h) {
        image = new NativeImage(w, h, true);
        resources = TextureResources.from2dImage(id::toString, image);
    }

    NativeImage getPixels() { return image; }

    void upload() {
        image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), resources.texture());
    }

    void draw(GuiGraphicsExtractor draw, int left, int top, int w, int h) {
        draw.blit(resources.textureView(), resources.sampler(), left, top, left + w, top + h, 0, 1, 0, 1);
    }

    @Override public void close() {
        resources.close();
        image.close();
    }
}
