package com.kkclient.mixin;

import com.kkclient.module.ModuleManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Block Outline: hides the block selection box for a cleaner view. */
@Mixin(RenderGlobal.class)
public class MixinRenderGlobal {

    @Inject(method = "drawSelectionBox", at = @At("HEAD"), cancellable = true)
    private void kkclient$blockOutline(EntityPlayer player, MovingObjectPosition hit,
                                       int execute, float partialTicks, CallbackInfo ci) {
        if (ModuleManager.isEnabled("blockoutline")) {
            ci.cancel();
        }
    }
}
