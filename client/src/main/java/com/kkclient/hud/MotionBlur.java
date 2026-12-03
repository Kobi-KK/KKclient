package com.kkclient.hud;

import com.kkclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/**
 * Cheap feedback motion blur.
 *
 * The previous frame is kept in a texture and drawn over the new world with an
 * alpha before the HUD is drawn. The result is copied back each frame, which
 * produces trailing frames. Runs in the 2D overlay projection: Pre(ALL) fires
 * before Forge calls setupOverlayRendering(), so we have to call it ourselves.
 */
public final class MotionBlur {

    private static final float OPACITY = 0.55f;

    private int texture = -1;
    private int textureWidth;
    private int textureHeight;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPreOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (!ModuleManager.isEnabled("motionblur")
                || mc.gameSettings.hideGUI
                || mc.currentScreen != null
                || mc.theWorld == null) {
            return;
        }
        int width = mc.displayWidth;
        int height = mc.displayHeight;
        if (width <= 0 || height <= 0) {
            return;
        }

        ScaledResolution resolution = new ScaledResolution(mc);
        boolean depthWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean blendWasOn = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean textureWasOn = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean lightingWasOn = GL11.glIsEnabled(GL11.GL_LIGHTING);

        try {
            // Pre(ALL) happens before the GUI projection exists. Set it up now;
            // Forge sets it again immediately afterwards.
            mc.entityRenderer.setupOverlayRendering();
            GlStateManager.disableDepth();
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GlStateManager.disableLighting();
            GL11.glDisable(GL11.GL_LIGHTING);
            GlStateManager.enableBlend();
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(1f, 1f, 1f, 1f);

            GlStateManager.enableTexture2D();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            if (this.texture == -1) {
                this.texture = GL11.glGenTextures();
            }
            GlStateManager.bindTexture(this.texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);

            boolean resized = width != this.textureWidth || height != this.textureHeight;
            if (resized) {
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, width, height, 0,
                        GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
                this.textureWidth = width;
                this.textureHeight = height;
            } else {
                drawBlur(resolution.getScaledWidth(), resolution.getScaledHeight());
            }
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        } catch (RuntimeException ignored) {
            // Never let a driver quirk break rendering.
        } finally {
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.bindTexture(0);
            if (!textureWasOn) {
                GlStateManager.disableTexture2D();
                GL11.glDisable(GL11.GL_TEXTURE_2D);
            } else {
                GlStateManager.enableTexture2D();
                GL11.glEnable(GL11.GL_TEXTURE_2D);
            }
            if (!blendWasOn) {
                GlStateManager.disableBlend();
                GL11.glDisable(GL11.GL_BLEND);
            }
            if (lightingWasOn) {
                GlStateManager.enableLighting();
                GL11.glEnable(GL11.GL_LIGHTING);
            }
            if (depthWasOn) {
                GlStateManager.enableDepth();
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            }
        }
    }

    private void drawBlur(int screenWidth, int screenHeight) {
        // The default framebuffer's alpha channel is often zero, so modulating
        // by the texture alpha would make the whole trail invisible. Blend
        // with a constant alpha instead - that works with any framebuffer.
        GlStateManager.enableBlend();
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendColor(0f, 0f, 0f, OPACITY);
        GL11.glBlendFunc(GL14.GL_CONSTANT_ALPHA, GL14.GL_ONE_MINUS_CONSTANT_ALPHA);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, 1f);
        GL11.glVertex2f(0f, 0f);
        GL11.glTexCoord2f(0f, 0f);
        GL11.glVertex2f(0f, screenHeight);
        GL11.glTexCoord2f(1f, 0f);
        GL11.glVertex2f(screenWidth, screenHeight);
        GL11.glTexCoord2f(1f, 1f);
        GL11.glVertex2f(screenWidth, 0f);
        GL11.glEnd();
    }
}
