package com.kkclient.ui;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;

/**
 * Small reusable drawing helpers for the KKclient UI.
 *
 * Only immediate-mode GL with no textures. Every shape forces the texture unit
 * off with both GlStateManager <em>and</em> raw GL. Some resource packs and mods
 * change GL state behind GlStateManager's cache; if the cache thinks textures
 * are already off we would otherwise draw textured quads using the last atlas
 * coordinates, which shows up as random sprite fragments in the HUD.
 */
public final class Draw {

    /** Real GL state captured in {@link #beginShape()} and restored afterwards. */
    private static boolean alphaTestWasOn;
    private static boolean cullWasOn;

    private Draw() {
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static int color(int r, int g, int b, int a) {
        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private static void setColor(int c) {
        float a = ((c >> 24) & 0xFF) / 255f;
        float r = ((c >> 16) & 0xFF) / 255f;
        float g = ((c >> 8) & 0xFF) / 255f;
        float b = (c & 0xFF) / 255f;
        GlStateManager.color(r, g, b, a);
        GL11.glColor4f(r, g, b, a);
    }

    /** Forces an untextured, blended, white state regardless of GL cache drift. */
    private static void beginShape() {
        // Use texture unit 0 and clear both the raw binding and the cached
        // binding. If they disagree, later draws (the font in particular) skip
        // their own bind and sample the block atlas instead.
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.bindTexture(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GlStateManager.disableTexture2D();      // fix the cache to "disabled"
        GL11.glDisable(GL11.GL_TEXTURE_2D);     // and force the real GL state
        GlStateManager.enableBlend();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableLighting();
        GL11.glDisable(GL11.GL_LIGHTING);
        alphaTestWasOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        GlStateManager.disableAlpha();
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        cullWasOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_CULL_FACE);
    }

    /**
     * Leaves a texture-enabled, white state with texture 0 bound. Both the raw
     * binding and GlStateManager's cache agree, so any following textured draw
     * (font, items) binds for real.
     */
    private static void endShape() {
        GlStateManager.color(1f, 1f, 1f, 1f);
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GlStateManager.bindTexture(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GlStateManager.enableTexture2D();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        if (alphaTestWasOn) {
            GlStateManager.enableAlpha();
            GL11.glEnable(GL11.GL_ALPHA_TEST);
        }
        if (cullWasOn) {
            GlStateManager.enableCull();
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
    }

    /** Vertical gradient between two ARGB colors. */
    public static void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
        beginShape();
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_QUADS);
        setColor(top);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x2, y1);
        setColor(bottom);
        GL11.glVertex2f(x2, y2);
        GL11.glVertex2f(x1, y2);
        GL11.glEnd();
        GL11.glShadeModel(GL11.GL_FLAT);
        endShape();
    }

    /** Flat rectangle. */
    public static void rect(float x, float y, float w, float h, int color) {
        beginShape();
        setColor(color);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x, y + h);
        GL11.glEnd();
        endShape();
    }

    /** Rounded rectangle via a convex polygon with arc corners. */
    public static void roundedRect(float x, float y, float w, float h, float radius, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        float r = Math.min(radius, Math.min(w, h) / 2f);
        beginShape();
        setColor(color);

        // GL_POLYGON is deprecated and buggy on several drivers. A triangle
        // fan over the same convex outline is reliable everywhere.
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        int segments = 8;
        arc(x + r, y + r, r, 180, 270, segments);
        arc(x + w - r, y + r, r, 270, 360, segments, 1);
        arc(x + w - r, y + h - r, r, 0, 90, segments, 1);
        arc(x + r, y + h - r, r, 90, 180, segments, 1);
        GL11.glEnd();

        endShape();
    }

    private static void arc(float cx, float cy, float r, float startDeg, float endDeg, int segments) {
        arc(cx, cy, r, startDeg, endDeg, segments, 0);
    }

    private static void arc(float cx, float cy, float r, float startDeg, float endDeg,
                            int segments, int first) {
        for (int i = first; i <= segments; i++) {
            double angle = Math.toRadians(startDeg + (endDeg - startDeg) * i / (double) segments);
            GL11.glVertex2d(cx + Math.cos(angle) * r, cy + Math.sin(angle) * r);
        }
    }

    /** Draws text at an arbitrary scale, keeping the pixel font crisp-ish. */
    public static void scaledText(net.minecraft.client.gui.FontRenderer font, String text,
                                  float x, float y, int color, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0f);
        GlStateManager.scale(scale, scale, 1f);
        TextRenderer.draw(font, text, 0f, 0f, color, true);
        GlStateManager.popMatrix();
    }

    public static void centeredScaledText(net.minecraft.client.gui.FontRenderer font, String text,
                                          float centerX, float y, int color, float scale) {
        int width = font.getStringWidth(text);
        scaledText(font, text, centerX - width * scale / 2f, y, color, scale);
    }

    /** Filled convex polygon. Points must be in order. */
    public static void polygon(float[] xs, float[] ys, int color) {
        if (xs == null || ys == null || xs.length < 3 || xs.length != ys.length) {
            return;
        }
        beginShape();
        setColor(color);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        for (int i = 0; i < xs.length; i++) {
            GL11.glVertex2f(xs[i], ys[i]);
        }
        GL11.glEnd();
        endShape();
    }

    /** Closed polygon outline. */
    public static void lineLoop(float[] xs, float[] ys, int color, float width) {
        if (xs == null || ys == null || xs.length < 2 || xs.length != ys.length) {
            return;
        }
        beginShape();
        GL11.glLineWidth(width);
        setColor(color);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < xs.length; i++) {
            GL11.glVertex2f(xs[i], ys[i]);
        }
        GL11.glEnd();
        GL11.glLineWidth(1f);
        endShape();
    }

    public static void line(float x1, float y1, float x2, float y2, int color, float width) {
        beginShape();
        GL11.glLineWidth(width);
        setColor(color);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x2, y2);
        GL11.glEnd();
        GL11.glLineWidth(1f);
        endShape();
    }

    /** Filled circle (triangle fan). */
    public static void circle(float cx, float cy, float radius, int color, int segments) {
        if (radius <= 0f) {
            return;
        }
        beginShape();
        setColor(color);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(cx, cy);
        int steps = Math.max(8, segments);
        for (int i = 0; i <= steps; i++) {
            double angle = Math.PI * 2.0 * i / steps;
            GL11.glVertex2d(cx + Math.cos(angle) * radius, cy + Math.sin(angle) * radius);
        }
        GL11.glEnd();
        endShape();
    }

    /** Regular polygon outline (logo, gear). */
    public static void regularPolygon(float cx, float cy, float radius, int sides,
                                      int color, float width) {
        float[] xs = new float[sides];
        float[] ys = new float[sides];
        for (int i = 0; i < sides; i++) {
            double angle = -Math.PI / 2.0 + Math.PI * 2.0 * i / sides;
            xs[i] = (float) (cx + Math.cos(angle) * radius);
            ys[i] = (float) (cy + Math.sin(angle) * radius);
        }
        lineLoop(xs, ys, color, width);
    }

    /**
     * Draws a tiny pixel-art icon from rows of '#' (filled) and '.' (empty).
     * All pixels are emitted inside one GL begin/end, which keeps the mod menu
     * cheap even though every card has its own icon.
     */
    public static void pixelArt(String[] rows, float x, float y, float size, int color) {
        if (rows == null || rows.length == 0) {
            return;
        }
        int height = rows.length;
        int width = 0;
        for (String row : rows) {
            width = Math.max(width, row.length());
        }
        if (width == 0 || size <= 0f) {
            return;
        }
        float pixel = size / Math.max(width, height);
        beginShape();
        setColor(color);
        GL11.glBegin(GL11.GL_QUADS);
        for (int row = 0; row < height; row++) {
            String line = rows[row];
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == '.') {
                    continue;
                }
                float px = x + col * pixel;
                float py = y + row * pixel;
                GL11.glVertex2f(px, py);
                GL11.glVertex2f(px + pixel, py);
                GL11.glVertex2f(px + pixel, py + pixel);
                GL11.glVertex2f(px, py + pixel);
            }
        }
        GL11.glEnd();
        endShape();
    }
}
