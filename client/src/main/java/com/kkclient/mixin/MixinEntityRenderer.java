package com.kkclient.mixin;

import com.kkclient.module.ModuleManager;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hurt Cam: cancels the damage camera shake while the module is enabled. */
@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {

    @Inject(method = "hurtCameraEffect", at = @At("HEAD"), cancellable = true)
    private void kkclient$hurtCam(float partialTicks, CallbackInfo ci) {
        if (ModuleManager.isEnabled("hurtcam")) {
            ci.cancel();
        }
    }
}
