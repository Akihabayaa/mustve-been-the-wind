package com.example.dynamicwind.client;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Only discover renderer-specific targets when that renderer is installed. */
public final class RendererMixins implements IMixinConfigPlugin {
    @Override public List<String> getMixins() {
        var loader = FabricLoader.getInstance();
        var result = new ArrayList<String>();
        if (loader.isModLoaded("sodium")) {
            result.add("SodiumQuadMixin");
            result.add("SodiumContext");
            result.add("SodiumBlockMixin");
            result.add("SodiumUniformMixin");
        }
        if (loader.isModLoaded("iris")) result.add("IrisWindMixin");
        return result;
    }

    @Override public void onLoad(String name) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public void preApply(String target, ClassNode node, String name, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String name, IMixinInfo info) {}
}
