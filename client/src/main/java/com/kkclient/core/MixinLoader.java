package com.kkclient.core;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

import java.util.Map;

/**
 * Bootstraps SpongePowered Mixin for the Forge 1.8.9 environment.
 * Declared via the FMLCorePlugin manifest attribute.
 */
public class MixinLoader implements IFMLLoadingPlugin {

    public MixinLoader() {
        System.out.println("[KKclient] Bootstrapping Mixin");
        MixinBootstrap.init();
        Mixins.addConfiguration("mixins.kkclient.json");
        MixinEnvironment.getDefaultEnvironment().setSide(MixinEnvironment.Side.CLIENT);
    }

    @Override
    public String[] getASMTransformerClass() {
        return new String[0];
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
