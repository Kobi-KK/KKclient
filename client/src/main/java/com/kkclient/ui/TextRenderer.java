package com.kkclient.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Draws text straight from the vanilla font atlas with our own GL state.
 *
 * Why not just {@link FontRenderer#drawStringWithShadow}? The font renderer
 * binds its atlas through {@code TextureManager}, which delegates to
 * {@code GlStateManager.bindTexture}. That helper keeps a cache of the bound
 * texture, so if any mod or resource pack binds a texture with raw GL the
 * cache goes out of sync and the font's bind is skipped. Every glyph then
 * samples the block/item atlas, which looks like random sprite fragments in
 * the HUD.
 *
 * Binding the atlas with raw GL here (and matching the cache) removes the
 * whole class of bug. The glyph geometry mirrors vanilla's
 * {@code renderDefaultChar}, so the result is pixel-identical.
 */
public final class TextRenderer {

    private static final ResourceLocation FONT_TEXTURE =
            new ResourceLocation("textures/font/ascii.png");

    /** Vanilla font atlases are 128x128 with 8x8 glyph cells. */
    private static final float ATLAS_SIZE = 128.0f;
    private static final float GLYPH_HEIGHT = 7.99f;

    private static int atlasTexture;
    private static long atlasChecked;

    private TextRenderer() {
    }

    public static int width(FontRenderer font, String text) {
        return font == null || text == null ? 0 : font.getStringWidth(text);
    }

    public static void draw(FontRenderer font, String text, float x, float y, int color) {
        draw(font, text, x, y, color, true);
    }

    public static void draw(FontRenderer font, String text, int x, int y, int color) {
        draw(font, text, (float) x, (float) y, color, true);
    }

    public static void draw(FontRenderer font, String text, float x, float y, int color,
                            boolean shadow) {
        if (font == null || text == null || text.isEmpty()) {
            return;
        }
        // The atlas cell of a character is its code point only for ASCII. For
        // anything else defer to the vanilla renderer (whose atlas bind is
        // fixed by MixinFontRenderer) instead of drawing the wrong glyph.
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) >= 128) {
                if (shadow) {
                    font.drawStringWithShadow(text, x, y, color);
                } else {
                    font.drawString(text, (int) x, (int) y, color);
                }
                return;
            }
        }
        int texture = atlasTexture();
        if (texture <= 0) {
            // Atlas is not available (very early load). Fall back to vanilla.
            if (shadow) {
                font.drawStringWithShadow(text, x, y, color);
            } else {
                font.drawString(text, (int) x, (int) y, color);
            }
            return;
        }

        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.enableTexture2D();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GlStateManager.enableBlend();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableLighting();
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GlStateManager.bindTexture(texture);

        if (shadow) {
            int shadowColor = (color & 0xFF000000) | ((color & 0xFCFCFC) >> 2);
            drawGlyphs(font, text, x + 1.0f, y + 1.0f, shadowColor);
        }
        drawGlyphs(font, text, x, y, color);

        GlStateManager.color(1f, 1f, 1f, 1f);
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    private static void drawGlyphs(FontRenderer font, String text, float x, float y, int color) {
        float alpha = (color >>> 24) / 255f;
        float red = (color >> 16 & 0xFF) / 255f;
        float green = (color >> 8 & 0xFF) / 255f;
        float blue = (color & 0xFF) / 255f;
        GL11.glColor4f(red, green, blue, alpha);

        float posX = x;
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7' && i + 1 < text.length()) {
                // Skip formatting codes; our UI text never needs them.
                i++;
                continue;
            }
            int advance = font.getCharWidth(c);
            if (advance <= 0) {
                continue;
            }
            if (c == ' ' || c > 0xFF) {
                posX += advance;
                continue;
            }

            int cellX = (c % 16) * 8;
            int cellY = (c / 16) * 8;
            float u0 = cellX / ATLAS_SIZE;
            float v0 = cellY / ATLAS_SIZE;
            float u1 = (cellX + advance - 1.01f) / ATLAS_SIZE;
            float v1 = (cellY + GLYPH_HEIGHT) / ATLAS_SIZE;
            float right = posX + advance - 1.01f;

            GL11.glTexCoord2f(u0, v0);
            GL11.glVertex2f(posX, y);
            GL11.glTexCoord2f(u0, v1);
            GL11.glVertex2f(posX, y + GLYPH_HEIGHT);
            GL11.glTexCoord2f(u1, v1);
            GL11.glVertex2f(right, y + GLYPH_HEIGHT);
            GL11.glTexCoord2f(u1, v0);
            GL11.glVertex2f(right, y);

            posX += advance;
        }
        GL11.glEnd();
    }

    private static int atlasTexture() {
        long now = System.currentTimeMillis();
        if (atlasTexture > 0 && now - atlasChecked < 1000L) {
            return atlasTexture;
        }
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.getTextureManager() == null) {
                return atlasTexture;
            }
            ITextureObject texture = mc.getTextureManager().getTexture(FONT_TEXTURE);
            if (texture != null && texture.getGlTextureId() > 0) {
                atlasTexture = texture.getGlTextureId();
                atlasChecked = now;
            }
        } catch (RuntimeException ignored) {
            // Keep the last known id.
        }
        return atlasTexture;
    }
}
