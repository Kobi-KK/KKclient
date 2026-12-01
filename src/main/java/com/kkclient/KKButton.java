package com.kkclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

public class KKButton extends GuiButton {

    public KKButton(int buttonId, int x, int y, int widthIn, int heightIn, String buttonText) {
        super(buttonId, x, y, widthIn, heightIn, buttonText);
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!this.visible) return;
        boolean hovered = mouseX >= this.xPosition && mouseY >= this.yPosition
                && mouseX < this.xPosition + this.width && mouseY < this.yPosition + this.height;

        // White low-opacity rounded rect
        float alpha = hovered ? 0.35f : 0.18f;
        drawRoundedRect(this.xPosition, this.yPosition, this.width, this.height, 8, 1f, 1f, 1f, alpha);

        // Label
        int color = hovered ? 0xFFFFFFFF : 0xDDFFFFFF;
        this.drawCenteredString(mc.fontRendererObj, this.displayString,
                this.xPosition + this.width / 2, this.yPosition + (this.height - 8) / 2, color);
    }

    private void drawRoundedRect(int x, int y, int w, int h, int r, float rr, float gg, float bb, float aa) {
        GlStateManager.disableTexture2D();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(rr, gg, bb, aa);
        // simple: draw rect (approx rounded via smaller inner) - use GL_QUADS
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x + r, y);
        GL11.glVertex2f(x + w - r, y);
        GL11.glVertex2f(x + w - r, y + h);
        GL11.glVertex2f(x + r, y + h);
        GL11.glEnd();
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y + r);
        GL11.glVertex2f(x + w, y + r);
        GL11.glVertex2f(x + w, y + h - r);
        GL11.glVertex2f(x, y + h - r);
        GL11.glEnd();
        GL11.glDisable(GL11.GL_BLEND);
        GlStateManager.enableTexture2D();
    }
}