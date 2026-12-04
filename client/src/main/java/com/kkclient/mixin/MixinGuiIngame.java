package com.kkclient.mixin;

import com.kkclient.module.ModuleManager;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.scoreboard.ScoreObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the vanilla sidebar while the Scoreboard HUD module is on, so the
 * clean, layout-aware scoreboard drawn by
 * {@link com.kkclient.hud.HudOverlay} is the only one on screen.
 */
@Mixin(GuiIngame.class)
public class MixinGuiIngame {

    @Inject(method = "renderScoreboard", at = @At("HEAD"), cancellable = true)
    private void kkclient$customScoreboard(ScoreObjective objective,
                                           ScaledResolution resolution, CallbackInfo ci) {
        if (ModuleManager.isEnabled("scoreboard")) {
            ci.cancel();
        }
    }
}
