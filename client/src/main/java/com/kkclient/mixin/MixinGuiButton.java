package com.kkclient.mixin;

import com.kkclient.ui.KKButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restyles every vanilla button using the same flat, rounded KKclient look
 * as the custom title screen.
 *
 * The injection cancels the vanilla textured draw entirely. Subclasses that
 * override drawButton (sliders, custom widgets) keep their own rendering, and
 * KKButton itself overrides the method too, so there is no double-draw.
 */
@Mixin(GuiButton.class)
public class MixinGuiButton {

    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
    private void kkclient$drawStyled(Minecraft mc, int mouseX, int mouseY, CallbackInfo ci) {
        KKButton.drawStyled(mc, (GuiButton) (Object) this, mouseX, mouseY);
        ci.cancel();
    }
}
