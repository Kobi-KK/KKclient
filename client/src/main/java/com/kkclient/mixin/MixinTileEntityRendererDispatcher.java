package com.kkclient.mixin;

import com.kkclient.FpsBoost;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.TileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FPS Boost tile-entity culling: chests, signs, banners, skulls and similar
 * block entities stop rendering once they are far enough away. Gameplay and
 * block data are untouched; only the visual pass is skipped.
 */
@Mixin(TileEntityRendererDispatcher.class)
public class MixinTileEntityRendererDispatcher {

    @Inject(method = "renderTileEntity", at = @At("HEAD"), cancellable = true)
    private void kkclient$cullTileEntity(TileEntity tileentityIn,
                                         float partialTicks, int destroyStage,
                                         CallbackInfo ci) {
        if (FpsBoost.cullTileEntity(tileentityIn)) {
            ci.cancel();
        }
    }
}
