package com.kkclient.gui;

import com.kkclient.hud.HudLayout;
import com.kkclient.hud.HudOverlay;
import com.kkclient.ui.Draw;
import com.kkclient.ui.KKButton;
import com.kkclient.ui.TextRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.List;

/**
 * Drag-and-drop HUD editor.
 *
 * Open it with the HUD button in the mod menu. Enabled HUD elements are drawn
 * by {@link HudOverlay} underneath this screen; every element gets a box here.
 * Drag a box to move it, scroll over it to resize it, right click to reset it.
 * Only enabled modules are shown, so disable anything you do not want to place.
 */
public class HudEditorScreen extends GuiScreen {

    private static final int BTN_RESET = 0;
    private static final int BTN_DONE = 1;

    private final GuiScreen parent;
    private String selected;
    private boolean dragging;
    private int dragMouseX;
    private int dragMouseY;
    private float dragStartX;
    private float dragStartY;
    private int lastMouseX;
    private int lastMouseY;

    public HudEditorScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        this.buttonList.add(new KKButton(BTN_RESET, this.width - 126, 7, 56, 18, "RESET"));
        this.buttonList.add(new KKButton(BTN_DONE, this.width - 64, 7, 56, 18, "DONE"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;

        Draw.rect(0, 0, this.width, 30, 0xD908090C);
        Draw.rect(0, this.height - 22, this.width, 22, 0xD908090C);

        TextRenderer.draw(this.fontRendererObj, "HUD EDITOR", 8f, 10f, 0xFFFFFFFF, true);
        TextRenderer.draw(this.fontRendererObj, "ONLY ENABLED MODULES ARE SHOWN", 150f, 11f,
                0xFF7B7C86, true);

        String hint = "DRAG TO MOVE  -  SCROLL TO RESIZE  -  RIGHT CLICK TO RESET  -  ESC TO SAVE";
        Draw.centeredScaledText(this.fontRendererObj, hint, this.width / 2f,
                this.height - 15f, 0xFFB9BAC3, 0.85f);

        List<HudOverlay.HudBox> boxes = HudOverlay.boxes(this.width, this.height,
                this.fontRendererObj);
        if (boxes.isEmpty()) {
            Draw.centeredScaledText(this.fontRendererObj,
                    "NO HUD MODULES ENABLED - TURN THEM ON IN THE MOD MENU",
                    this.width / 2f, this.height / 2f - 4f, 0xFFD8D9DF, 1f);
        }
        for (HudOverlay.HudBox box : boxes) {
            boolean isSelected = box.id.equals(this.selected);
            boolean hovered = box.contains(mouseX, mouseY);
            int color = isSelected ? 0xFFFFFFFF : (hovered ? 0xCCFFFFFF : 0x66FFFFFF);
            float width = isSelected ? 1.6f : 1f;
            Draw.lineLoop(new float[]{box.x, box.x + box.w, box.x + box.w, box.x},
                    new float[]{box.y, box.y, box.y + box.h, box.y + box.h},
                    color, width);
            Draw.rect(box.x, box.y, 2, 2, color);

            HudLayout.Pos pos = HudLayout.get(box.id);
            String label = box.id + "  x" + (Math.round(pos.scale * 100f) / 100f);
            float labelY = box.y >= 12 ? box.y - 9f : box.y + box.h + 2f;
            TextRenderer.draw(this.fontRendererObj, label, box.x, labelY,
                    isSelected ? 0xFFFFFFFF : 0xFFB4B5BE, false);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private HudOverlay.HudBox hit(int mouseX, int mouseY) {
        for (HudOverlay.HudBox box : HudOverlay.boxes(this.width, this.height,
                this.fontRendererObj)) {
            if (box.contains(mouseX, mouseY)) {
                return box;
            }
        }
        return null;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        // A button (DONE / RESET) may have just changed the screen.
        if (this.mc.currentScreen != this) {
            return;
        }
        if (mouseButton == 1) {
            HudOverlay.HudBox box = hit(mouseX, mouseY);
            if (box != null) {
                HudLayout.reset(box.id);
                HudLayout.save();
                if (box.id.equals(this.selected)) {
                    this.selected = null;
                }
            }
            return;
        }
        if (mouseButton != 0) {
            return;
        }
        HudOverlay.HudBox box = hit(mouseX, mouseY);
        if (box != null) {
            this.selected = box.id;
            this.dragging = true;
            this.dragMouseX = mouseX;
            this.dragMouseY = mouseY;
            HudLayout.Pos pos = HudLayout.get(box.id);
            this.dragStartX = pos.x;
            this.dragStartY = pos.y;
        } else {
            this.selected = null;
            this.dragging = false;
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton,
                                  long timeSinceLastClick) {
        if (this.dragging && this.selected != null) {
            float dx = (mouseX - this.dragMouseX) / (float) this.width;
            float dy = (mouseY - this.dragMouseY) / (float) this.height;
            HudLayout.set(this.selected, this.dragStartX + dx, this.dragStartY + dy);
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (this.dragging) {
            this.dragging = false;
            HudLayout.save();
        }
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        int mouseX = Mouse.getEventX() * this.width / this.mc.displayWidth;
        int mouseY = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
        HudOverlay.HudBox box = hit(mouseX, mouseY);
        String id = box != null ? box.id : this.selected;
        if (id != null) {
            HudLayout.Pos pos = HudLayout.get(id);
            HudLayout.setScale(id, pos.scale + Integer.signum(wheel) * 0.05f);
            HudLayout.save();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            HudLayout.save();
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        if (keyCode == Keyboard.KEY_R && this.selected == null) {
            HudLayout.resetAll();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == BTN_RESET) {
            HudLayout.resetAll();
            this.selected = null;
        } else if (button.id == BTN_DONE) {
            HudLayout.save();
            this.mc.displayGuiScreen(this.parent);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
