package com.kkclient.gui;

import com.kkclient.KKClient;
import com.kkclient.module.Module;
import com.kkclient.module.ModuleManager;
import com.kkclient.ui.Draw;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;

/**
 * Lunar-style in-game mod menu opened with Right Shift.
 *
 * Categories live in a left sidebar and the toggles are a clipped, scrollable
 * list so the same screen works at every GUI scale.
 */
public class KKModMenu extends GuiScreen {

    private static final int ROW_HEIGHT = 30;

    private final GuiScreen parent;
    private String category = ModuleManager.CAT_ALL;
    private int scroll;

    public KKModMenu(GuiScreen parent) {
        this.parent = parent;
    }

    public GuiScreen getParentScreen() {
        return this.parent;
    }

    // ------------------------------------------------------------------ layout

    private int panelWidth() {
        return Math.min(this.width - 20, 540);
    }

    private int panelHeight() {
        return Math.min(this.height - 20, 348);
    }

    private int panelX() {
        return (this.width - panelWidth()) / 2;
    }

    private int panelY() {
        return (this.height - panelHeight()) / 2;
    }

    private int sidebarWidth() {
        return panelWidth() < 380 ? 88 : 104;
    }

    private int listX() {
        return panelX() + sidebarWidth() + 12;
    }

    private int listY() {
        return panelY() + 52;
    }

    private int listWidth() {
        return panelWidth() - sidebarWidth() - 24;
    }

    private int listHeight() {
        return panelHeight() - 52 - 26;
    }

    private int categoryY(int index) {
        return panelY() + 54 + index * 22;
    }

    private List<Module> visibleModules() {
        return ModuleManager.byCategory(this.category);
    }

    private int maxScroll() {
        int content = visibleModules().size() * ROW_HEIGHT;
        return Math.max(0, content - listHeight());
    }

    private void clampScroll() {
        if (this.scroll < 0) {
            this.scroll = 0;
        }
        int max = maxScroll();
        if (this.scroll > max) {
            this.scroll = max;
        }
    }

    // ------------------------------------------------------------------ render

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        int px = panelX();
        int py = panelY();
        int pw = panelWidth();
        int ph = panelHeight();

        Draw.rect(0, 0, this.width, this.height, 0xB80A0A0E);
        Draw.roundedRect(px - 1, py - 1, pw + 2, ph + 2, 12f, 0x22FFFFFF);
        Draw.roundedRect(px, py, pw, ph, 11f, 0xF5121217);

        Draw.scaledText(this.fontRendererObj, "KKclient Mods", px + 18, py + 14, 0xFFFFFFFF, 1.3f);
        String hint = "Right Shift to close";
        this.fontRendererObj.drawStringWithShadow(hint,
                px + pw - 18 - this.fontRendererObj.getStringWidth(hint), py + 17, 0xFF7C7C88);
        Draw.rect(px + 18, py + 40, pw - 36, 1, 0x24FFFFFF);

        drawSidebar(px, py, pw, mouseX, mouseY);
        drawModules(px, py, mouseX, mouseY);

        String footer = visibleModules().size() + " modules | " + countEnabled() + " enabled";
        this.fontRendererObj.drawStringWithShadow(footer, px + 18, py + ph - 16, 0xFF6F6F7A);
        String version = "v" + KKClient.VERSION;
        this.fontRendererObj.drawStringWithShadow(version,
                px + pw - 18 - this.fontRendererObj.getStringWidth(version), py + ph - 16, 0xFF6F6F7A);
    }

    private int countEnabled() {
        int count = 0;
        for (Module module : ModuleManager.all()) {
            if (module.isEnabled()) {
                count++;
            }
        }
        return count;
    }

    private void drawSidebar(int px, int py, int pw, int mouseX, int mouseY) {
        List<String> categories = ModuleManager.CATEGORIES;
        for (int i = 0; i < categories.size(); i++) {
            String name = categories.get(i);
            int y = categoryY(i);
            boolean selected = name.equalsIgnoreCase(this.category);
            boolean hovered = mouseX >= px + 10 && mouseX < px + sidebarWidth() - 2
                    && mouseY >= y - 4 && mouseY < y + 16;
            if (selected) {
                Draw.roundedRect(px + 10, y - 4, sidebarWidth() - 20, 20, 5f, 0x1FFFFFFF);
                Draw.rect(px + 10, y - 4, 2, 20, 0xFFFFFFFF);
            } else if (hovered) {
                Draw.roundedRect(px + 10, y - 4, sidebarWidth() - 20, 20, 5f, 0x12FFFFFF);
            }
            int color = selected ? 0xFFFFFFFF : (hovered ? 0xFFD2D2DA : 0xFF8E8E9A);
            this.fontRendererObj.drawStringWithShadow(name, px + 22, y, color);
        }
    }

    private void drawModules(int px, int py, int mouseX, int mouseY) {
        int lx = listX();
        int ly = listY();
        int lw = listWidth();
        int lh = listHeight();
        List<Module> modules = visibleModules();

        clampScroll();
        ScaledResolution resolution = new ScaledResolution(this.mc);
        int scale = resolution.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(lx * scale, this.mc.displayHeight - (ly + lh) * scale, lw * scale, lh * scale);
        try {
            for (int i = 0; i < modules.size(); i++) {
                Module module = modules.get(i);
                int rowY = ly + i * ROW_HEIGHT - this.scroll;
                if (rowY + ROW_HEIGHT < ly || rowY > ly + lh) {
                    continue;
                }
                boolean hovered = mouseX >= lx && mouseX < lx + lw
                        && mouseY >= Math.max(ly, rowY) && mouseY < Math.min(ly + lh, rowY + ROW_HEIGHT);
                Draw.roundedRect(lx, rowY, lw, ROW_HEIGHT - 4, 6f,
                        hovered ? 0x24FFFFFF : 0x12FFFFFF);
                if (module.isEnabled()) {
                    Draw.rect(lx, rowY + 6, 2, ROW_HEIGHT - 16, 0xFFFFFFFF);
                }
                this.fontRendererObj.drawStringWithShadow(module.getName(), lx + 10, rowY + 5, 0xFFFFFFFF);
                this.fontRendererObj.drawStringWithShadow(module.getCategory(),
                        lx + 10 + this.fontRendererObj.getStringWidth(module.getName()) + 8,
                        rowY + 6, 0xFF6F6F7A);
                String description = fit(module.getDescription(), (int) ((lw - 62) / 0.75f));
                Draw.scaledText(this.fontRendererObj, description, lx + 10, rowY + 16,
                        0xFF9A9AA6, 0.75f);
                drawToggle(lx + lw - 38, rowY + 8, module.isEnabled());
            }
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }

        drawScrollbar(lx, ly, lw, lh, modules.size());
    }

    private void drawToggle(int x, int y, boolean on) {
        Draw.roundedRect(x, y, 28, 14, 7f, on ? 0xFFEFEFEF : 0x33FFFFFF);
        Draw.roundedRect(on ? x + 16 : x + 2, y + 2, 10, 10, 5f, on ? 0xFF141418 : 0xFFAFAFB8);
    }

    private void drawScrollbar(int lx, int ly, int lw, int lh, int count) {
        int max = maxScroll();
        if (max <= 0) {
            return;
        }
        int trackX = lx + lw + 4;
        Draw.roundedRect(trackX, ly, 2, lh, 1f, 0x18FFFFFF);
        int content = count * ROW_HEIGHT;
        int thumbHeight = Math.max(18, (int) (lh * (lh / (float) content)));
        int thumbY = ly + (int) ((lh - thumbHeight) * (this.scroll / (float) max));
        Draw.roundedRect(trackX, thumbY, 2, thumbHeight, 1f, 0x99FFFFFF);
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

    // ------------------------------------------------------------------- input

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) {
            super.mouseClicked(mouseX, mouseY, mouseButton);
            return;
        }
        int px = panelX();
        int py = panelY();
        int pw = panelWidth();

        if (mouseX >= px + pw - 28 && mouseX < px + pw - 8
                && mouseY >= py + 10 && mouseY < py + 30) {
            close();
            return;
        }

        List<String> categories = ModuleManager.CATEGORIES;
        for (int i = 0; i < categories.size(); i++) {
            int y = categoryY(i);
            if (mouseX >= px + 10 && mouseX < px + sidebarWidth() - 2
                    && mouseY >= y - 4 && mouseY < y + 16) {
                this.category = categories.get(i);
                this.scroll = 0;
                return;
            }
        }

        int lx = listX();
        int ly = listY();
        if (mouseX >= lx && mouseX < lx + listWidth() && mouseY >= ly && mouseY < ly + listHeight()) {
            int index = (mouseY - ly + this.scroll) / ROW_HEIGHT;
            List<Module> modules = visibleModules();
            if (index >= 0 && index < modules.size()) {
                ModuleManager.toggle(modules.get(index).getId());
                return;
            }
        }

        if (mouseX < px || mouseX >= px + pw || mouseY < py || mouseY >= py + panelHeight()) {
            close();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            this.scroll -= Integer.signum(wheel) * 24;
            clampScroll();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    private void close() {
        this.mc.displayGuiScreen(this.parent);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
