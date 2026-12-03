package com.kkclient.hud;

import com.kkclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.shader.Framebuffer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/**
 * Framebuffer ping-pong motion blur (the same technique FrostClient uses for
 * 1.8.9, originally by Moulberry).
 *
 * Two off-screen buffers hold the accumulated frame. Each frame we copy the
 * current frame into one buffer, blend the previous buffer over it, then draw
 * the result back into the main framebuffer. Because the buffers are real
 * textures (not a copy of the window), alpha blending works even when the
 * window framebuffer has no alpha channel, and the projection is set up
 * explicitly so it does not matter when Forge fires the event.
 */
public final class MotionBlur {

    /** How much of the previous frame survives each frame (0..1). */
    private static final float TRAIL = 0.66f;

    private Framebuffer previous;
    private Framebuffer current;
    private boolean resetPending;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPreOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (!ModuleManager.isEnabled("motionblur")) {
            if (this.previous != null || this.current != null) {
                freeBuffers();
                // deleteFramebuffer() unbinds to FBO 0; restore the main one
                // because Forge is still drawing the overlay into it.
                if (mc.getFramebuffer() != null) {
                    mc.getFramebuffer().bindFramebuffer(true);
                }
            }
            return;
        }
        if (mc.gameSettings.hideGUI
                || mc.currentScreen != null
                || mc.theWorld == null
                || mc.getFramebuffer() == null
                || !OpenGlHelper.isFramebufferEnabled()) {
            // Do not accumulate frames from before a menu / world change.
            this.resetPending = true;
            return;
        }

        int width = mc.getFramebuffer().framebufferWidth;
        int height = mc.getFramebuffer().framebufferHeight;
        if (width <= 0 || height <= 0) {
            return;
        }

        boolean depthWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean blendWasOn = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean fogWasOn = GL11.glIsEnabled(GL11.GL_FOG);
        boolean lightingWasOn = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean scissorWasOn = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        boolean alphaWasOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);

        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();

        try {
            this.previous = resize(this.previous, width, height);
            this.current = resize(this.current, width, height);
            if (this.previous == null || this.current == null) {
                return;
            }
            if (this.resetPending) {
                this.resetPending = false;
                this.previous.framebufferClear();
                this.current.framebufferClear();
            }

            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.enableTexture2D();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GlStateManager.disableDepth();
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GlStateManager.disableFog();
            GL11.glDisable(GL11.GL_FOG);
            GlStateManager.disableLighting();
            GL11.glDisable(GL11.GL_LIGHTING);
            // Forge enables alpha test before the overlay. The framebuffer
            // alpha can be zero, which would discard every blur quad.
            GlStateManager.disableAlpha();
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);

            // Physical-pixel ortho, exactly like the overlay projection but
            // sized to the framebuffer texture.
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.loadIdentity();
            GlStateManager.ortho(0.0D, width, height, 0.0D, 1000.0D, 3000.0D);
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.loadIdentity();
            GlStateManager.translate(0f, 0f, -2000f);

            // 1. Copy the freshly rendered frame into `current`.
            this.current.framebufferClear();
            this.current.bindFramebuffer(true);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 0, 1);
            GlStateManager.disableBlend();
            GL11.glDisable(GL11.GL_BLEND);
            bindFramebufferTexture(mc.getFramebuffer());
            GlStateManager.color(1f, 1f, 1f, 1f);
            drawTexturedRect(0f, 0f, width, height, 0f, 1f, 0f, 1f);

            // 2. Blend the previous accumulated frame over it.
            GlStateManager.enableBlend();
            GL11.glEnable(GL11.GL_BLEND);
            bindFramebufferTexture(this.previous);
            GlStateManager.color(1f, 1f, 1f, TRAIL);
            drawTexturedRect(0f, 0f, width, height, 0f, 1f, 1f, 0f);

            // 3. Draw the new accumulation back onto the screen.
            mc.getFramebuffer().bindFramebuffer(true);
            bindFramebufferTexture(this.current);
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.enableBlend();
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1,
                    GL11.GL_ONE_MINUS_SRC_ALPHA);
            drawTexturedRect(0f, 0f, width, height, 0f, 1f, 0f, 1f);

            Framebuffer swap = this.previous;
            this.previous = this.current;
            this.current = swap;
        } catch (RuntimeException ignored) {
            // A driver or world change must never break rendering.
        } finally {
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.popMatrix();

            if (mc.getFramebuffer() != null) {
                mc.getFramebuffer().bindFramebuffer(true);
            }
            GlStateManager.color(1f, 1f, 1f, 1f);
            GL11.glColor4f(1f, 1f, 1f, 1f);
            GlStateManager.bindTexture(0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            GlStateManager.enableTexture2D();
            GL11.glEnable(GL11.GL_TEXTURE_2D);

            if (depthWasOn) {
                GlStateManager.enableDepth();
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            } else {
                GlStateManager.disableDepth();
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            if (fogWasOn) {
                GlStateManager.enableFog();
                GL11.glEnable(GL11.GL_FOG);
            }
            if (lightingWasOn) {
                GlStateManager.enableLighting();
                GL11.glEnable(GL11.GL_LIGHTING);
            }
            if (blendWasOn) {
                GlStateManager.enableBlend();
                GL11.glEnable(GL11.GL_BLEND);
            } else {
                GlStateManager.disableBlend();
                GL11.glDisable(GL11.GL_BLEND);
            }
            if (scissorWasOn) {
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
            }
            if (alphaWasOn) {
                GlStateManager.enableAlpha();
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
            }
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    1, 0);
        }
    }

    /** Releases both buffers when the module is switched off (saves ~16 MB). */
    private void freeBuffers() {
        if (this.previous != null) {
            this.previous.deleteFramebuffer();
            this.previous = null;
        }
        if (this.current != null) {
            this.current.deleteFramebuffer();
            this.current = null;
        }
    }

    private static Framebuffer resize(Framebuffer framebuffer, int width, int height) {
        if (framebuffer == null) {
            // No depth attachment: the blur never reads or writes depth and
            // this halves the memory used on low-end GPUs.
            framebuffer = new Framebuffer(width, height, false);
        } else if (framebuffer.framebufferWidth != width
                || framebuffer.framebufferHeight != height) {
            framebuffer.createBindFramebuffer(width, height);
        }
        framebuffer.setFramebufferFilter(GL11.GL_NEAREST);
        return framebuffer;
    }

    /**
     * Binds a framebuffer texture with raw GL as well as through
     * GlStateManager. {@code bindFramebufferTexture()} only uses the cached
     * helper, which can skip the real bind after another mod desyncs it.
     */
    private static void bindFramebufferTexture(Framebuffer framebuffer) {
        GlStateManager.bindTexture(framebuffer.framebufferTexture);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, framebuffer.framebufferTexture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
    }

    private static void drawTexturedRect(float x, float y, float width, float height,
                                         float uMin, float uMax, float vMin, float vMax) {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer renderer = tessellator.getWorldRenderer();
        renderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        renderer.pos(x, y + height, 0.0D).tex(uMin, vMax).endVertex();
        renderer.pos(x + width, y + height, 0.0D).tex(uMax, vMax).endVertex();
        renderer.pos(x + width, y, 0.0D).tex(uMax, vMin).endVertex();
        renderer.pos(x, y, 0.0D).tex(uMin, vMin).endVertex();
        tessellator.draw();
    }
}
