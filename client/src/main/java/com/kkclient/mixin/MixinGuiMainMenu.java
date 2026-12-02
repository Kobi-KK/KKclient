package com.kkclient.mixin;

import com.kkclient.ui.KKMainMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replace the vanilla main menu with KKMainMenu as soon as it initialises.
 *
 * Injecting at RETURN of initGui is safe: by then the vanilla screen exists,
 * and we simply hand control to our own GuiScreen (which does not re-enter
 * GuiMainMenu, so there is no recursion).
 */
@Mixin(GuiMainMenu.class)
public class MixinGuiMainMenu {

    @Inject(method = "initGui", at = @At("RETURN"))
    private void kkclient$replaceMainMenu(CallbackInfo ci) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof GuiMainMenu) {
            mc.displayGuiScreen(new KKMainMenu());
        }
    }
}
