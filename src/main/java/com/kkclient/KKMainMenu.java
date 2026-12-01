package com.kkclient;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

import java.awt.Color;

public class KKMainMenu extends GuiScreen {

    private static final int BTN_W = 200;
    private static final int BTN_H = 30;

    @Override
    public void initGui() {
        this.buttonList.clear();
        int cx = this.width / 2;
        int startY = this.height / 2 - 10;
        // White low-opacity rounded buttons
        this.buttonList.add(new KKButton(0, cx - BTN_W / 2, startY, BTN_W, BTN_H, "Singleplayer"));
        this.buttonList.add(new KKButton(1, cx - BTN_W / 2, startY + 40, BTN_W, BTN_H, "Multiplayer"));
        this.buttonList.add(new KKButton(2, cx - BTN_W / 2, startY + 80, BTN_W, BTN_H, "Options"));
        this.buttonList.add(new KKButton(3, cx - BTN_W / 2, startY + 120, BTN_W, BTN_H, "Quit Game"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // Cozy gradient background
        drawGradientRect(0, 0, this.width, this.height,
                new Color(26, 26, 46, 255).getRGB(),
                new Color(10, 10, 20, 255).getRGB());

        // Title text (no Minecraft logo image)
        String title = "KKclient";
        int tw = this.fontRendererObj.getStringWidth(title);
        this.fontRendererObj.drawStringWithShadow(title, (this.width - tw) / 2, this.height / 4, 0xFFFFFF);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            this.mc.displayGuiScreen(new net.minecraft.client.gui.GuiSelectWorld(this));
        } else if (button.id == 1) {
            this.mc.displayGuiScreen(new net.minecraft.client.gui.GuiMultiplayer(this));
        } else if (button.id == 2) {
            this.mc.displayGuiScreen(new net.minecraft.client.gui.GuiOptions(this, this.mc.gameSettings));
        } else if (button.id == 3) {
            this.mc.shutdown();
        }
    }

    private void drawGradientRect(int x1, int y1, int x2, int y2, int topColor, int bottomColor) {
        GlStateManager.disableTexture2D();
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_QUADS);
        // top
        int a = (topColor >> 24) & 0xFF;
        int r = (topColor >> 16) & 0xFF;
        int g = (topColor >> 8) & 0xFF;
        int b = topColor & 0xFF;
        GL11.glColor4f(r / 255f, g / 255f, b / 255f, a / 255f);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x2, y1);
        // bottom
        a = (bottomColor >> 24) & 0xFF;
        r = (bottomColor >> 16) & 0xFF;
        g = (bottomColor >> 8) & 0xFF;
        b = bottomColor & 0xFF;
        GL11.glColor4f(r / 255f, g / 255f, b / 255f, a / 255f);
        GL11.glVertex2f(x2, y2);
        GL11.glVertex2f(x1, y2);
        GL11.glEnd();
        GL11.glShadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
    }
}