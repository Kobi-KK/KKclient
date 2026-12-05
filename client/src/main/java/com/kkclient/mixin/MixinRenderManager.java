package com.kkclient.mixin;

import com.kkclient.FpsBoost;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FPS Boost entity culling: skip distant entity draw calls. The x/y/z values
 * are already camera-relative, so the distance check is basically free.
 */
@Mixin(RenderManager.class)
public class MixinRenderManager {

    @Inject(method = "doRenderEntity", at = @At("HEAD"), cancellable = true)
    private void kkclient$cullEntity(Entity entity, double x, double y, double z,
                                     float entityYaw, float partialTicks,
                                     boolean hideDebugBox,
                                     CallbackInfoReturnable<Boolean> cir) {
        if (FpsBoost.cullEntity(entity, x, y, z)) {
            cir.setReturnValue(false);
        }
    }
}
