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
 * The injection cancels the vanilla textured draw for ordinary buttons.
 * Subclasses that override drawButton keep their own rendering, and buttons
 * that override mouseDragged (sliders, volume controls) are left to vanilla
 * because their handle is drawn from inside drawButton.
 */
@Mixin(GuiButton.class)
public class MixinGuiButton {

    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
    private void kkclient$drawStyled(Minecraft mc, int mouseX, int mouseY, CallbackInfo ci) {
        GuiButton button = (GuiButton) (Object) this;
        // Sliders and volume controls override mouseDragged, which vanilla
        // calls from the end of drawButton. Cancel the draw for those and the
        // handle never updates, so leave their vanilla rendering intact.
        if (KKButton.hasCustomDrag(button)) {
            return;
        }
        KKButton.drawStyled(mc, button, mouseX, mouseY);
        ci.cancel();
    }
}
