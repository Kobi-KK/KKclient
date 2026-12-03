package com.kkclient.mixin;

import com.kkclient.module.ModuleManager;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Particle Changer: stop new particles from being added while the module is
 * enabled. This is the single biggest client-side FPS win in busy fights.
 */
@Mixin(EffectRenderer.class)
public class MixinEffectRenderer {

    @Inject(method = "addEffect", at = @At("HEAD"), cancellable = true)
    private void kkclient$particleChanger(EntityFX effect, CallbackInfo ci) {
        if (ModuleManager.isEnabled("particlechanger")
                || ModuleManager.isEnabled("fpsboost")) {
            ci.cancel();
        }
    }
}
