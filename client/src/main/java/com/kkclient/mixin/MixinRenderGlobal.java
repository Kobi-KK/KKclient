package com.kkclient.mixin;

import com.kkclient.FpsBoost;
import com.kkclient.module.ModuleManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Block Outline: hides the block selection box for a cleaner view.
 *
 * FPS Boost also removes the sky dome, cloud layers and world border, which
 * are large per-frame geometry/overdraw passes on low-end GPUs.
 */
@Mixin(RenderGlobal.class)
public class MixinRenderGlobal {

    @Inject(method = "drawSelectionBox", at = @At("HEAD"), cancellable = true)
    private void kkclient$blockOutline(EntityPlayer player, MovingObjectPosition hit,
                                       int execute, float partialTicks, CallbackInfo ci) {
        if (ModuleManager.isEnabled("blockoutline")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void kkclient$fpsBoostSky(float partialTicks, int pass, CallbackInfo ci) {
        if (FpsBoost.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void kkclient$fpsBoostClouds(float partialTicks, int pass, CallbackInfo ci) {
        if (FpsBoost.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderWorldBorder", at = @At("HEAD"), cancellable = true)
    private void kkclient$fpsBoostWorldBorder(Entity entityIn, float partialTicks,
                                              CallbackInfo ci) {
        if (FpsBoost.isActive()) {
            ci.cancel();
        }
    }
}
