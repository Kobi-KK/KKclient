package com.kkclient.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

/**
 * Flat, monochrome button with a short (~150 ms) hover animation.
 */
public class KKButton extends GuiButton {

    private float hover = 0f;
    private long lastUpdate = System.currentTimeMillis();

    public KKButton(int id, int x, int y, int width, int height, String text) {
        super(id, x, y, width, height, text);
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!this.visible) {
            return;
        }
        boolean hovered = mouseX >= this.xPosition && mouseY >= this.yPosition
                && mouseX < this.xPosition + this.width && mouseY < this.yPosition + this.height;

        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - this.lastUpdate) / 1000f);
        this.lastUpdate = now;
        float target = hovered ? 1f : 0f;
        this.hover += (target - this.hover) * Math.min(1f, dt * 12f);

        int fillAlpha = (int) (Draw.lerp(0.07f, 0.18f, this.hover) * 255);
        Draw.roundedRect(this.xPosition, this.yPosition, this.width, this.height, 6f,
                Draw.color(255, 255, 255, fillAlpha));

        int borderAlpha = (int) (Draw.lerp(0.16f, 0.40f, this.hover) * 255);
        // thin top/bottom accents read as a border without a second polygon
        Draw.rect(this.xPosition + 4, this.yPosition, this.width - 8, 1,
                Draw.color(255, 255, 255, borderAlpha));

        int textColor = hovered ? 0xFFFFFFFF : 0xFFD8D8D8;
        this.drawCenteredString(mc.fontRendererObj, this.displayString,
                this.xPosition + this.width / 2, this.yPosition + (this.height - 8) / 2, textColor);
    }
}
