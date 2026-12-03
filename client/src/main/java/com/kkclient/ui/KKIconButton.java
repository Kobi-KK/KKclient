package com.kkclient.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

/**
 * Small square icon button used for the corner shortcuts on the title screen.
 */
public class KKIconButton extends GuiButton {

    public static final int ICON_MODS = 0;
    public static final int ICON_GEAR = 1;

    private final int icon;
    private float hover;
    private long lastUpdate = System.currentTimeMillis();

    public KKIconButton(int id, int x, int y, int width, int height, int icon) {
        super(id, x, y, width, height, "");
        this.icon = icon;
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!this.visible) {
            return;
        }
        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - this.lastUpdate) / 1000f);
        this.lastUpdate = now;
        boolean hovered = this.enabled && mouseX >= this.xPosition && mouseY >= this.yPosition
                && mouseX < this.xPosition + this.width && mouseY < this.yPosition + this.height;
        this.hover += ((hovered ? 1f : 0f) - this.hover) * Math.min(1f, dt * 12f);

        int border = (int) (Draw.lerp(0.14f, 0.40f, this.hover) * 255);
        Draw.roundedRect(this.xPosition, this.yPosition, this.width, this.height, 4f,
                Draw.color(255, 255, 255, border));
        Draw.roundedRect(this.xPosition + 1, this.yPosition + 1,
                this.width - 2, this.height - 2, 3.5f, Draw.color(14, 16, 21, 245));
        if (this.hover > 0.01f) {
            Draw.roundedRect(this.xPosition + 1, this.yPosition + 1,
                    this.width - 2, this.height - 2, 3.5f,
                    Draw.color(255, 255, 255, (int) (this.hover * 18)));
        }

        float cx = this.xPosition + this.width / 2f;
        float cy = this.yPosition + this.height / 2f;
        int color = this.hover > 0.45f ? 0xFFFFFFFF : 0xFFD5D5DC;
        if (this.icon == ICON_MODS) {
            float s = 4.5f;
            float g = 1.5f;
            Draw.rect(cx - s - g, cy - s - g, s, s, color);
            Draw.rect(cx + g, cy - s - g, s, s, color);
            Draw.rect(cx - s - g, cy + g, s, s, color);
            Draw.rect(cx + g, cy + g, s, s, color);
        } else {
            float r = 6.2f;
            Draw.regularPolygon(cx, cy, r, 8, color, 1.3f);
            for (int i = 0; i < 8; i++) {
                double angle = -Math.PI / 2.0 + Math.PI * 2.0 * i / 8.0;
                Draw.line((float) (cx + Math.cos(angle) * r),
                        (float) (cy + Math.sin(angle) * r),
                        (float) (cx + Math.cos(angle) * (r + 2.2f)),
                        (float) (cy + Math.sin(angle) * (r + 2.2f)), color, 1.3f);
            }
            Draw.circle(cx, cy, 2.3f, Draw.color(14, 16, 21, 255), 14);
        }
    }
}
