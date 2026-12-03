package com.kkclient.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes sure the font atlas is really bound before a string is drawn.
 *
 * Some resource packs, OptiFine and other mods bind textures with raw GL calls,
 * which leaves GlStateManager's cache out of sync with the real bound texture.
 * The font renderer then skips its own bind and every glyph samples whatever
 * atlas happens to be active - the HUD looks like random item sprites.
 *
 * We bind the font texture with raw GL (so the real state is correct) and also
 * through GlStateManager (so its cache agrees), which makes all glyph binds
 * inside this string safe again.
 */
@Mixin(FontRenderer.class)
public class MixinFontRenderer {

    private static final ResourceLocation ASCII_FONT =
            new ResourceLocation("textures/font/ascii.png");

    private static int kkclient$fontTexture;
    private static long kkclient$fontRefresh;

    @Inject(method = "renderString", at = @At("HEAD"))
    private void kkclient$forceFontTexture(String text, float x, float y, int color,
                                           boolean dropShadow, CallbackInfoReturnable<Integer> cir) {
        long now = System.currentTimeMillis();
        if (kkclient$fontTexture == 0 || now - kkclient$fontRefresh > 3000L) {
            kkclient$fontRefresh = now;
            try {
                Minecraft mc = Minecraft.getMinecraft();
                ITextureObject texture = mc.getTextureManager().getTexture(ASCII_FONT);
                if (texture != null && texture.getGlTextureId() > 0) {
                    kkclient$fontTexture = texture.getGlTextureId();
                }
            } catch (RuntimeException ignored) {
                // Keep the previous id; the font renderer still binds below.
            }
        }
        if (kkclient$fontTexture > 0) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, kkclient$fontTexture);
            GlStateManager.bindTexture(kkclient$fontTexture);
        }
    }
}
