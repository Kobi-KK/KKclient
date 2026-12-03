package com.kkclient.mixin;

import com.kkclient.FontHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes sure the vanilla font atlas is really bound before a string is drawn.
 *
 * Some resource packs, OptiFine and other mods bind textures with raw GL calls,
 * which leaves GlStateManager's cache out of sync with the real bound texture.
 * The font renderer then skips its own bind and every glyph samples whatever
 * atlas happens to be active - text looks like random item sprites.
 *
 * We bind the atlas with raw GL (so the real state is correct) and also
 * through GlStateManager (so its cache agrees), which makes all glyph binds
 * inside this string safe again.
 */
@Mixin(FontRenderer.class)
public class MixinFontRenderer {

    private static final ResourceLocation ASCII_FONT =
            new ResourceLocation("textures/font/ascii.png");

    @Inject(method = "renderString", at = @At("HEAD"))
    private void kkclient$forceFontTexture(String text, float x, float y, int color,
                                           boolean dropShadow, CallbackInfoReturnable<Integer> cir) {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.getTextureManager() == null) {
                return;
            }
            ITextureObject texture = mc.getTextureManager().getTexture(ASCII_FONT);
            if (texture != null && texture.getGlTextureId() > 0) {
                int id = texture.getGlTextureId();
                GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
                GlStateManager.bindTexture(id);
                FontHook.applied = true;
            }
        } catch (RuntimeException ignored) {
            // The font renderer still binds on its own if the lookup fails.
        }
    }
}
