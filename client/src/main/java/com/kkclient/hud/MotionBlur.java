package com.kkclient.hud;

import com.kkclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/**
 * Cheap framebuffer-based motion blur.
 *
 * The previous blended frame is kept in a texture, drawn back over the world
 * with an alpha, and the result is copied again for the next frame. That
 * feedback loop produces the trailing effect without shaders or extra FBOs.
 * Disabled by default because it costs a full-screen copy per frame.
 */
public final class MotionBlur {

    private static final float OPACITY = 0.45f;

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

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GlStateManager.enableTexture2D();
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
                GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
            } else {
                drawBlur(event.resolution.getScaledWidth(), event.resolution.getScaledHeight());
                GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
            }
        } catch (RuntimeException ignored) {
            // Never let a driver quirk break the HUD.
        } finally {
            GlStateManager.color(1f, 1f, 1f, 1f);
            GL11.glPopAttrib();
        }
    }

    private void drawBlur(int screenWidth, int screenHeight) {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(1f, 1f, 1f, OPACITY);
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
