package com.kkclient.mixin;

import com.kkclient.KKConfig;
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
 * The replacement can be turned off from the launcher (Settings -> Fancy main
 * menu) which is stored in config/kkclient.properties.
 */
@Mixin(GuiMainMenu.class)
public class MixinGuiMainMenu {

    @Inject(method = "initGui", at = @At("RETURN"))
    private void kkclient$replaceMainMenu(CallbackInfo ci) {
        if (!KKConfig.fancyMenu()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof GuiMainMenu) {
            mc.displayGuiScreen(new KKMainMenu());
        }
    }
}
