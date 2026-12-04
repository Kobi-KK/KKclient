package com.kkclient.gui;

import com.kkclient.cosmetic.Cosmetics;
import com.kkclient.ui.Draw;
import com.kkclient.ui.KKButton;
import com.kkclient.ui.SkinPreview;
import com.kkclient.ui.TextRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/**
 * In-game skin and cape screen.
 *
 * Put skin.png / cape.png in the kkclient folder, or type a Minecraft
 * username and download that player's current skin. The preview uses the same
 * model as the title screen and updates as soon as a file changes.
 */
public class KKSkinScreen extends GuiScreen {

    private static final int BTN_DONE = 0;
    private static final int BTN_FOLDER = 1;
    private static final int BTN_RELOAD = 2;
    private static final int BTN_DOWNLOAD = 3;

    private final GuiScreen parent;
    private GuiTextField usernameField;

    public KKSkinScreen(GuiScreen parent) {
        this.parent = parent;
    }

    private int left() {
        return Math.max(16, this.width / 12);
    }

    private int contentWidth() {
        return Math.max(210, (int) (this.width * 0.52f));
    }

    private int fieldY() {
        return Math.max(120, (int) (this.height * 0.46f));
    }

    private int fieldWidth() {
        return Math.max(120, contentWidth() - 78);
    }

    private float previewX() {
        return this.width * 0.80f;
    }

    private float previewY() {
        return this.height * 0.78f;
    }

    private float previewScale() {
        // Width-capped so the model never grows into the buttons on the left.
        return Math.max(24f, Math.min(this.height * 0.30f, this.width * 0.16f));
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        int left = left();
        int bottom = this.height - 30;
        this.buttonList.add(new KKButton(BTN_DONE, left, bottom, 64, 20, "DONE"));
        this.buttonList.add(new KKButton(BTN_FOLDER, left + 72, bottom, 104, 20, "OPEN FOLDER"));
        this.buttonList.add(new KKButton(BTN_RELOAD, left + 184, bottom, 74, 20, "RELOAD"));
        this.buttonList.add(new KKButton(BTN_DOWNLOAD, left + fieldWidth() + 6,
                fieldY() - 1, 66, 20, "GET SKIN"));

        String name = this.usernameField == null ? "" : this.usernameField.getText();
        if (name.isEmpty() && this.mc.getSession() != null) {
            name = this.mc.getSession().getUsername();
        }
        this.usernameField = new GuiTextField(10, this.fontRendererObj,
                left, fieldY(), fieldWidth(), 20);
        this.usernameField.setMaxStringLength(16);
        this.usernameField.setText(name == null ? "" : name);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Draw.gradient(0, 0, this.width, this.height, 0xFF06070A, 0xFF10141B);
        Draw.rect(0, 0, this.width, this.height, 0xB0000000);

        int left = left();
        int maxText = contentWidth();
        float titleScale = Math.max(1.4f, Math.min(2.1f, this.height / 300f));

        Draw.scaledText(this.fontRendererObj, "SKIN & CAPE", left, 24f, 0xFFFFFFFF, titleScale);
        TextRenderer.draw(this.fontRendererObj, "CUSTOM SKIN, CAPE AND MOJANG DOWNLOAD",
                left, 24f + 10f * titleScale + 5f, 0xFF71727C, true);

        String folder = "Folder: " + (Cosmetics.folder() == null
                ? "kkclient" : Cosmetics.folder().getAbsolutePath());
        TextRenderer.draw(this.fontRendererObj, fit(folder, this.width - left * 2),
                left, 74f, 0xFF8A8B95, true);

        int stateY = 92;
        String skin = "Skin: " + (Cosmetics.hasCustomSkin()
                ? "custom skin.png" : "Mojang skin");
        String cape = "Cape: " + (Cosmetics.hasCustomCape()
                ? "custom cape.png" : "none");
        TextRenderer.draw(this.fontRendererObj, skin, left, stateY,
                Cosmetics.hasCustomSkin() ? 0xFF8FD39B : 0xFFB9BAC3, true);
        TextRenderer.draw(this.fontRendererObj, cape, left, stateY + 12,
                Cosmetics.hasCustomCape() ? 0xFF8FD39B : 0xFFB9BAC3, true);
        TextRenderer.draw(this.fontRendererObj,
                "skin.png 64x64  -  cape.png 64x32  -  replace them any time",
                left, stateY + 30, 0xFF71727C, true);

        TextRenderer.draw(this.fontRendererObj, "MOJANG USERNAME",
                left, fieldY() - 14f, 0xFF8A8B95, true);
        this.usernameField.drawTextBox();

        String status = Cosmetics.status();
        if (status != null && !status.isEmpty()) {
            TextRenderer.draw(this.fontRendererObj, fit(status, Math.max(160, maxText)),
                    left, fieldY() + 28f, 0xFFD8D9DF, true);
        }

        String previewLabel = "PREVIEW";
        float labelY = previewY() + 6f;
        TextRenderer.draw(this.fontRendererObj, previewLabel,
                previewX() - this.fontRendererObj.getStringWidth(previewLabel) / 2f,
                labelY, 0xFF5F606A, true);
        Draw.roundedRect(previewX() - previewScale() * 0.32f, previewY() - 3f,
                previewScale() * 0.64f, 6f, 3f, 0x33000000);

        SkinPreview.draw(this.mc, previewX(), previewY(), previewScale(),
                Cosmetics.previewSkin());

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        this.usernameField.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        if (keyCode == Keyboard.KEY_RETURN) {
            download();
            return;
        }
        if (this.usernameField.isFocused()) {
            this.usernameField.textboxKeyTyped(typedChar, keyCode);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == BTN_DONE) {
            this.mc.displayGuiScreen(this.parent);
        } else if (button.id == BTN_FOLDER) {
            Cosmetics.openFolder();
        } else if (button.id == BTN_RELOAD) {
            Cosmetics.reload(true);
        } else if (button.id == BTN_DOWNLOAD) {
            download();
        }
    }

    private void download() {
        String name = this.usernameField.getText().trim();
        if (name.isEmpty() && this.mc.getSession() != null) {
            name = this.mc.getSession().getUsername();
            this.usernameField.setText(name == null ? "" : name);
        }
        Cosmetics.downloadProfile(name);
    }

    private String fit(String text, int maxWidth) {
        if (this.fontRendererObj.getStringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        String trimmed = text;
        while (trimmed.length() > 0
                && this.fontRendererObj.getStringWidth(trimmed + ellipsis) > maxWidth) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + ellipsis;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
