package com.kkclient.ui;

import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

/**
 * Small reusable drawing helpers for the KKclient UI.
 * Cheap, immediate-mode GL only (no textures, no framebuffers).
 */
public final class Draw {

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
        GL11.glColor4f(r, g, b, a);
    }

    /** Vertical gradient between two ARGB colors. */
    public static void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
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
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    /** Flat rectangle. */
    public static void rect(float x, float y, float w, float h, int color) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        setColor(color);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x, y + h);
        GL11.glEnd();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    /** Rounded rectangle via a convex polygon with arc corners. */
    public static void roundedRect(float x, float y, float w, float h, float radius, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        float r = Math.min(radius, Math.min(w, h) / 2f);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        setColor(color);

        GL11.glBegin(GL11.GL_POLYGON);
        int segments = 8;
        arc(x + r, y + r, r, 180, 270, segments);
        arc(x + w - r, y + r, r, 270, 360, segments);
        arc(x + w - r, y + h - r, r, 0, 90, segments);
        arc(x + r, y + h - r, r, 90, 180, segments);
        GL11.glEnd();

        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    private static void arc(float cx, float cy, float r, float startDeg, float endDeg, int segments) {
        for (int i = 0; i <= segments; i++) {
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
        font.drawStringWithShadow(text, 0, 0, color);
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
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        setColor(color);
        GL11.glBegin(GL11.GL_POLYGON);
        for (int i = 0; i < xs.length; i++) {
            GL11.glVertex2f(xs[i], ys[i]);
        }
        GL11.glEnd();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    /** Closed polygon outline. */
    public static void lineLoop(float[] xs, float[] ys, int color, float width) {
        if (xs == null || ys == null || xs.length < 2 || xs.length != ys.length) {
            return;
        }
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glLineWidth(width);
        setColor(color);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < xs.length; i++) {
            GL11.glVertex2f(xs[i], ys[i]);
        }
        GL11.glEnd();
        GL11.glLineWidth(1f);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    public static void line(float x1, float y1, float x2, float y2, int color, float width) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glLineWidth(width);
        setColor(color);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x2, y2);
        GL11.glEnd();
        GL11.glLineWidth(1f);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    /** Filled circle (triangle fan). */
    public static void circle(float cx, float cy, float radius, int color, int segments) {
        if (radius <= 0f) {
            return;
        }
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        setColor(color);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(cx, cy);
        int steps = Math.max(8, segments);
        for (int i = 0; i <= steps; i++) {
            double angle = Math.PI * 2.0 * i / steps;
            GL11.glVertex2d(cx + Math.cos(angle) * radius, cy + Math.sin(angle) * radius);
        }
        GL11.glEnd();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    /** Regular polygon outline (used for the KK hexagon logo). */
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
}
