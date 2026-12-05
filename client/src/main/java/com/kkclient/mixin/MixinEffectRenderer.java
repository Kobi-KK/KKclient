package com.kkclient.mixin;

import com.kkclient.FpsBoost;
import com.kkclient.module.ModuleManager;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Particle Changer: stop new particles from being added while the module is
 * enabled. FPS Boost also skips drawing the remaining particle layers, which
 * saves the per-particle matrix/GL work even when the list is already empty.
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

    @Inject(method = "renderParticles", at = @At("HEAD"), cancellable = true)
    private void kkclient$fpsBoostParticles(Entity entityIn, float partialTicks,
                                            CallbackInfo ci) {
        if (FpsBoost.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderLitParticles", at = @At("HEAD"), cancellable = true)
    private void kkclient$fpsBoostLitParticles(Entity entityIn, float partialTick,
                                               CallbackInfo ci) {
        if (FpsBoost.isActive()) {
            ci.cancel();
        }
    }
}
