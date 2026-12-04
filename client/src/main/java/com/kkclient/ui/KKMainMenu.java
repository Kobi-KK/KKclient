package com.kkclient.ui;

import com.kkclient.KKClient;
import com.kkclient.cosmetic.Cosmetics;
import com.kkclient.gui.KKModMenu;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;

/**
 * Minimal title screen: wordmark, three actions, and small corner shortcuts.
 */
public class KKMainMenu extends GuiScreen {

    private static final int BTN_PLAY = 0;
    private static final int BTN_MULTIPLAYER = 1;
    private static final int BTN_QUIT = 2;
    private static final int BTN_MODS = 3;
    private static final int BTN_SETTINGS = 4;

    private static final String[] LABELS = {"PLAY", "MULTIPLAYER", "QUIT"};

    @Override
    public void initGui() {
        this.buttonList.clear();
        int bw = Math.min(228, this.width - 40);
        int bh = 20;
        int gap = 7;
        int cx = this.width / 2;
        int startY = (int) (this.height * 0.48f);

        for (int i = 0; i < LABELS.length; i++) {
            this.buttonList.add(new KKButton(i, cx - bw / 2, startY + i * (bh + gap), bw, bh, LABELS[i]));
        }

        this.buttonList.add(new KKIconButton(BTN_MODS, 8, this.height - 30, 22, 22,
                KKIconButton.ICON_MODS));
        this.buttonList.add(new KKIconButton(BTN_SETTINGS, this.width - 30, this.height - 30, 22, 22,
                KKIconButton.ICON_GEAR));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawBackground();

        // 3D player skin on the left, drawn from the real player model so the
        // hat, jacket and sleeve layers show. The rest of the title screen is
        // untouched.
        if (this.width >= 380) {
            // Keep the model clear of the centred buttons on small windows by
            // capping its size against the screen width as well as height.
            float skinX = this.width * 0.12f;
            float skinFeet = this.height * 0.82f;
            float skinScale = Math.min(this.height * 0.29f, this.width * 0.145f);
            Draw.roundedRect(skinX - skinScale * 0.32f, skinFeet - 3f,
                    skinScale * 0.64f, 6f, 3f, 0x33000000);
            SkinPreview.draw(this.mc, skinX, skinFeet, skinScale,
                    Cosmetics.previewSkin());
        }

        float cx = this.width / 2f;
        float logoY = (float) (this.height * 0.30f);
        float scale = Math.max(1.6f, Math.min(2.4f, this.height / 420f * 2.2f));
        drawSpacedText("KKCLIENT", cx, logoY, scale, 2.2f, 0xFFFFFFFF);

        String subtitle = "MINECRAFT 1.8.9";
        TextRenderer.draw(this.fontRendererObj, subtitle,
                cx - this.fontRendererObj.getStringWidth(subtitle) / 2f,
                logoY + 10f * scale + 8f, 0xFF6E6F79, true);

        super.drawScreen(mouseX, mouseY, partialTicks);

        String made = "Made by Kobi";
        TextRenderer.draw(this.fontRendererObj, made,
                cx - this.fontRendererObj.getStringWidth(made) / 2f,
                this.height - 12f, 0xFF5C5D66, true);

        TextRenderer.draw(this.fontRendererObj, "v" + KKClient.VERSION, 6f, 6f, 0xFF4C4D56, true);
    }

    private void drawBackground() {
        Draw.gradient(0, 0, this.width, this.height, 0xFF06070A, 0xFF10141B);
        Draw.gradient(0, 0, this.width, this.height / 3, 0x55000000, 0x00000000);
        Draw.gradient(0, this.height * 2 / 3, this.width, this.height, 0x00000000, 0x77000000);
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
        if (button.id == BTN_PLAY) {
            this.mc.displayGuiScreen(new GuiSelectWorld(this));
        } else if (button.id == BTN_MULTIPLAYER) {
            this.mc.displayGuiScreen(new GuiMultiplayer(this));
        } else if (button.id == BTN_QUIT) {
            this.mc.shutdown();
        } else if (button.id == BTN_MODS) {
            this.mc.displayGuiScreen(new KKModMenu(this));
        } else if (button.id == BTN_SETTINGS) {
            this.mc.displayGuiScreen(new GuiOptions(this, this.mc.gameSettings));
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
