package com.kkclient.mixin;

import com.kkclient.cosmetic.Cosmetics;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the local custom skin and cape.
 *
 * We only replace the textures for {@code Minecraft.thePlayer}; every other
 * player keeps the skin the server gave them. Disabling the Custom Skin /
 * Custom Cape module makes the injections return the vanilla value again.
 */
@Mixin(AbstractClientPlayer.class)
public class MixinAbstractClientPlayer {

    // getLocationSkin(String) is a separate static overload with one argument;
    // the callback argument count pins these injections to the no-arg version.
    @Inject(method = "getLocationSkin", at = @At("HEAD"), cancellable = true)
    private void kkclient$customSkin(CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation skin = Cosmetics.localSkin((EntityPlayer) (Object) this);
        if (skin != null) {
            cir.setReturnValue(skin);
        }
    }

    @Inject(method = "getLocationCape", at = @At("HEAD"), cancellable = true)
    private void kkclient$customCape(CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation cape = Cosmetics.localCape((EntityPlayer) (Object) this);
        if (cape != null) {
            cir.setReturnValue(cape);
        }
    }

    @Inject(method = "getSkinType", at = @At("HEAD"), cancellable = true)
    private void kkclient$customSkinType(CallbackInfoReturnable<String> cir) {
        if (Cosmetics.localSkin((EntityPlayer) (Object) this) != null) {
            cir.setReturnValue("default");
        }
    }
}
