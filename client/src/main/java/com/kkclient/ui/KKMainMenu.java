package com.kkclient.ui;

import com.kkclient.KKClient;
import com.kkclient.gui.KKModMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.gui.GuiButton;

/**
 * Minimal, modern, dark main menu. Replaces the vanilla GuiMainMenu.
 */
public class KKMainMenu extends GuiScreen {

    @Override
    public void initGui() {
        this.buttonList.clear();
        int bw = 200;
        int bh = 24;
        int gap = 8;
        int cx = this.width / 2;
        int startY = this.height / 2 - (5 * (bh + gap)) / 2 + 24;

        this.buttonList.add(new KKButton(0, cx - bw / 2, startY, bw, bh, "Singleplayer"));
        this.buttonList.add(new KKButton(1, cx - bw / 2, startY + bh + gap, bw, bh, "Multiplayer"));
        this.buttonList.add(new KKButton(2, cx - bw / 2, startY + 2 * (bh + gap), bw, bh, "Mods"));
        this.buttonList.add(new KKButton(3, cx - bw / 2, startY + 3 * (bh + gap), bw, bh, "Options"));
        this.buttonList.add(new KKButton(4, cx - bw / 2, startY + 4 * (bh + gap), bw, bh, "Quit"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // Dark gradient background.
        Draw.gradient(0, 0, this.width, this.height, 0xFF0B0B0F, 0xFF15151C);
        drawParticles();

        // Wordmark + version.
        float scale = 3.0f;
        Draw.centeredScaledText(this.fontRendererObj, "KKclient",
                this.width / 2f, this.height / 2f - 120, 0xFFFFFFFF, scale);

        String version = "v" + KKClient.VERSION;
        int vw = this.fontRendererObj.getStringWidth(version);
        this.fontRendererObj.drawStringWithShadow(version,
                this.width / 2 - vw / 2,
                (int) (this.height / 2f - 120 + 8 * scale + 8),
                0xFF8B8B96);

        // Vanilla buttons are drawn by super.
        super.drawScreen(mouseX, mouseY, partialTicks);

        String footer = "Minecraft 1.8.9 | KKclient " + KKClient.VERSION + " | Right Shift opens mods";
        this.fontRendererObj.drawStringWithShadow(footer, 4, this.height - 12, 0xFF8B8B96);
    }

    private void drawParticles() {
        long now = System.currentTimeMillis();
        float time = now / 1000f;
        for (int i = 0; i < 28; i++) {
            float seed = i * 97.31f;
            float x = ((seed * 13.7f + time * 6f * (1 + (i % 5) * 0.2f)) % (this.width + 40)) - 20;
            float y = ((seed * 7.3f + time * 3f * (1 + (i % 3) * 0.25f)) % (this.height + 40)) - 20;
            float alphaBase = 0.05f + 0.05f * (float) Math.sin(time + i);
            int alpha = (int) (Math.max(0.02f, alphaBase) * 255);
            int color = (alpha << 24) | 0x00FFFFFF;
            float size = 1.5f + (i % 3) * 0.5f;
            Draw.rect(x, y, size, size, color);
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
