package com.kkclient.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

/**
 * Draws a blocky player model straight into a GUI.
 *
 * No world or entity renderer is involved, so this works on the title screen
 * before a world exists. The model is the normal vanilla {@link ModelPlayer},
 * which means the custom skin, hat layer and jacket/sleeve overlays all show
 * exactly like they do in game.
 *
 * The model transform mirrors what vanilla does for the player preview in the
 * survival inventory ({@code GuiInventory.drawEntityOnScreen} plus the
 * {@code RendererLivingEntity} body flips). The net matrix there is
 * {@code diag(scale, scale, -scale)}: Y is already "down" in Minecraft models,
 * and the negative Z turns the face (-Z in model space) toward the camera.
 * The feet of the model sit 1.5 blocks below its origin, so the origin is
 * lifted by that much to put the feet exactly on the requested Y.
 */
public final class SkinPreview {

    private static final ModelPlayer MODEL = new ModelPlayer(0.0F, false);

    private static final Entity DUMMY = new Entity((World) null) {
        @Override
        protected void entityInit() {
        }

        @Override
        protected void readEntityFromNBT(NBTTagCompound tag) {
        }

        @Override
        protected void writeEntityToNBT(NBTTagCompound tag) {
        }

        @Override
        public boolean isSneaking() {
            return false;
        }

        @Override
        public boolean isRiding() {
            return false;
        }
    };

    /** Model height below the origin, in blocks (feet). */
    private static final float FEET_OFFSET = 1.5F;

    private SkinPreview() {
    }

    /**
     * @param x     screen x of the model's centre line
     * @param y     screen y of the model's feet
     * @param scale pixels per model block
     * @param skin  skin texture to bind
     */
    public static void draw(Minecraft mc, float x, float y, float scale, ResourceLocation skin) {
        if (mc == null || skin == null || scale <= 0f) {
            return;
        }
        boolean depthWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean alphaWasOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean cullWasOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);

        GlStateManager.pushMatrix();
        GlStateManager.enableDepth();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GlStateManager.enableAlpha();
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
        GlStateManager.disableCull();
        GL11.glDisable(GL11.GL_CULL_FACE);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableColorMaterial();
        GlStateManager.color(1f, 1f, 1f, 1f);

        GlStateManager.translate(x, y, 50f);
        GlStateManager.scale(scale, scale, -scale);
        GlStateManager.translate(0f, -FEET_OFFSET, 0f);

        // Match the vanilla inventory highlight: set up the lights while the
        // frame is rotated, then rotate back so only the lighting changes.
        GlStateManager.rotate(135f, 0f, 1f, 0f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.rotate(-135f, 0f, 1f, 0f);

        try {
            TextureManager textures = mc.getTextureManager();
            textures.bindTexture(skin);
            ITextureObject texture = textures.getTexture(skin);
            if (texture != null && texture.getGlTextureId() > 0) {
                int id = texture.getGlTextureId();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
                GlStateManager.bindTexture(id);
            }
            GlStateManager.color(1f, 1f, 1f, 1f);
            MODEL.render(DUMMY, 0f, 0f, 0f, 0f, 0f, 0.0625f);
        } finally {
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableColorMaterial();
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.popMatrix();

            if (!depthWasOn) {
                GlStateManager.disableDepth();
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            if (!alphaWasOn) {
                GlStateManager.disableAlpha();
                GL11.glDisable(GL11.GL_ALPHA_TEST);
            }
            if (cullWasOn) {
                GlStateManager.enableCull();
                GL11.glEnable(GL11.GL_CULL_FACE);
            } else {
                GlStateManager.disableCull();
                GL11.glDisable(GL11.GL_CULL_FACE);
            }
        }
    }
}
