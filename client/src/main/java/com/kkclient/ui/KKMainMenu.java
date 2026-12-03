package com.kkclient.ui;

import com.kkclient.KKClient;
import com.kkclient.gui.KKModMenu;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;

/**
 * Clean, Lunar-inspired title screen: dark vignette, hexagon mark, spaced
 * wordmark and a stack of thin translucent buttons.
 */
public class KKMainMenu extends GuiScreen {

    private static final String[] LABELS = {
            "SINGLEPLAYER", "MULTIPLAYER", "MODS", "OPTIONS", "QUIT"
    };

    @Override
    public void initGui() {
        this.buttonList.clear();
        int bw = Math.min(240, this.width - 32);
        int bh = 20;
        int gap = 6;
        int cx = this.width / 2;
        int startY = (int) (this.height * 0.42f);

        for (int i = 0; i < LABELS.length; i++) {
            this.buttonList.add(new KKButton(i, cx - bw / 2, startY + i * (bh + gap), bw, bh, LABELS[i]));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawBackground();

        float cx = this.width / 2f;
        float logoY = (float) (this.height * 0.22f);
        float radius = Math.max(13f, Math.min(24f, Math.min(this.width, this.height) * 0.052f));

        Draw.regularPolygon(cx, logoY, radius, 6, 0xFFFFFFFF, 2f);
        Draw.circle(cx, logoY, radius * 0.28f, 0xFFFFFFFF, 20);

        float scale = Math.max(1.35f, Math.min(2.2f, this.height / 480f * 2.2f));
        drawSpacedText("KKCLIENT", cx, logoY + radius + 12f, scale, 1.5f, 0xFFFFFFFF);

        String subtitle = "MINECRAFT 1.8.9";
        this.fontRendererObj.drawStringWithShadow(subtitle,
                (int) (cx - this.fontRendererObj.getStringWidth(subtitle) / 2f),
                (int) (logoY + radius + 18f + 8f * scale), 0xFF74747F);

        super.drawScreen(mouseX, mouseY, partialTicks);

        this.fontRendererObj.drawStringWithShadow("KKCLIENT v" + KKClient.VERSION, 5,
                this.height - 12, 0xFF676772);
        String hint = "RIGHT SHIFT  /  MODS";
        this.fontRendererObj.drawStringWithShadow(hint,
                this.width - 5 - this.fontRendererObj.getStringWidth(hint),
                this.height - 12, 0xFF676772);
    }

    private void drawBackground() {
        Draw.gradient(0, 0, this.width, this.height, 0xFF07080B, 0xFF141820);
        float cx = this.width / 2f;
        float cy = (float) (this.height * 0.30f);
        float glow = Math.max(120f, Math.min(this.width, this.height) * 0.55f);
        Draw.circle(cx, cy, glow, 0x08FFFFFF, 64);
        Draw.circle(cx, cy, glow * 0.62f, 0x07FFFFFF, 56);
        Draw.gradient(0, 0, this.width, this.height / 4, 0x66000000, 0x00000000);
        Draw.gradient(0, this.height * 3 / 4, this.width, this.height, 0x00000000, 0x88000000);
    }

    private void drawSpacedText(String text, float centerX, float y, float scale,
                                float spacing, int color) {
        float total = 0f;
        for (int i = 0; i < text.length(); i++) {
            total += this.fontRendererObj.getCharWidth(text.charAt(i)) * scale;
            if (i < text.length() - 1) {
                total += spacing;
            }
        }
        float x = centerX - total / 2f;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            Draw.scaledText(this.fontRendererObj, String.valueOf(c), x, y, color, scale);
            x += this.fontRendererObj.getCharWidth(c) * scale + spacing;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            this.mc.displayGuiScreen(new GuiSelectWorld(this));
        } else if (button.id == 1) {
            this.mc.displayGuiScreen(new GuiMultiplayer(this));
        } else if (button.id == 2) {
            this.mc.displayGuiScreen(new KKModMenu(this));
        } else if (button.id == 3) {
            this.mc.displayGuiScreen(new GuiOptions(this, this.mc.gameSettings));
        } else if (button.id == 4) {
            this.mc.shutdown();
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
