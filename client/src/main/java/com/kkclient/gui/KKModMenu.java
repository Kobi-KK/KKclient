package com.kkclient.gui;

import com.kkclient.KKClient;
import com.kkclient.module.Module;
import com.kkclient.module.ModuleManager;
import com.kkclient.ui.Draw;
import com.kkclient.ui.TextRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lunar-style card grid mod menu, opened with Right Shift.
 *
 * Tabs filter by category, the search box filters by name, and every card can
 * be clicked to toggle its module. All drawing is clipped to the grid so
 * nothing can leak onto the screen while scrolling.
 */
public class KKModMenu extends GuiScreen {

    private static final int CARD_HEIGHT = 86;
    private static final int CARD_GAP = 8;
    private static final int FOOTER_HEIGHT = 16;

    private static final String[] TAB_LABELS = {"ALL", "HUD", "PVP", "PERF", "UTIL", "COSM"};
    private static final String[] TAB_CATEGORIES = {
            ModuleManager.CAT_ALL, ModuleManager.CAT_HUD, ModuleManager.CAT_PVP,
            ModuleManager.CAT_PERFORMANCE, ModuleManager.CAT_UTILITY, ModuleManager.CAT_COSMETICS
    };

    private final GuiScreen parent;
    private String category = ModuleManager.CAT_ALL;
    private String search = "";
    private boolean searchFocused;
    private int scroll;

    public KKModMenu(GuiScreen parent) {
        this.parent = parent;
    }

    public GuiScreen getParentScreen() {
        return this.parent;
    }

    /** True while the search field owns the keyboard (so Shift types, not closes). */
    public boolean isSearchFocused() {
        return this.searchFocused;
    }

    // ------------------------------------------------------------------ layout

    private int panelWidth() {
        return Math.min(this.width - 16, 660);
    }

    private int panelHeight() {
        return Math.min(this.height - 16, 430);
    }

    private int panelX() {
        return (this.width - panelWidth()) / 2;
    }

    private int panelY() {
        return (this.height - panelHeight()) / 2;
    }

    private int tabsY() {
        return panelY() + 36;
    }

    private int gridX() {
        return panelX() + 12;
    }

    private int gridY() {
        return panelY() + 62;
    }

    private int gridWidth() {
        return panelWidth() - 24;
    }

    private int gridHeight() {
        return panelHeight() - 62 - FOOTER_HEIGHT - 8;
    }

    private boolean showSearch() {
        return panelWidth() >= 470;
    }

    private int searchWidth() {
        return 132;
    }

    private int searchX() {
        return panelX() + panelWidth() - 14 - searchWidth();
    }

    private int searchY() {
        return tabsY();
    }

    private int columns() {
        int w = panelWidth();
        if (w >= 560) {
            return 3;
        }
        return w >= 350 ? 2 : 1;
    }

    private int cardWidth() {
        int cols = columns();
        return (gridWidth() - (cols - 1) * CARD_GAP) / cols;
    }

    private List<Module> visibleModules() {
        List<Module> base = ModuleManager.byCategory(this.category);
        if (this.search.trim().isEmpty()) {
            return base;
        }
        String needle = this.search.trim().toLowerCase();
        List<Module> result = new ArrayList<Module>();
        for (Module module : base) {
            if (module.getName().toLowerCase().contains(needle)
                    || module.getDescription().toLowerCase().contains(needle)
                    || module.getCategory().toLowerCase().contains(needle)) {
                result.add(module);
            }
        }
        return result;
    }

    private int rows(int count) {
        int cols = columns();
        return (count + cols - 1) / cols;
    }

    private int contentHeight() {
        int rows = rows(visibleModules().size());
        return rows <= 0 ? 0 : rows * CARD_HEIGHT + (rows - 1) * CARD_GAP;
    }

    private int maxScroll() {
        return Math.max(0, contentHeight() - gridHeight());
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

        Draw.rect(0, 0, this.width, this.height, 0xC4060709);
        Draw.circle(px + pw / 2f, py + ph / 2f, Math.min(this.width, this.height) * 0.5f, 0x06FFFFFF, 48);
        Draw.roundedRect(px - 1, py - 1, pw + 2, ph + 2, 10f, 0x24FFFFFF);
        Draw.roundedRect(px, py, pw, ph, 9f, 0xFA0E1014);

        drawHeader(px, py, pw, mouseX, mouseY);
        drawTabs(px, py, pw, mouseX, mouseY);
        drawGrid(mouseX, mouseY);
        drawFooter(px, py, pw, ph, mouseX, mouseY);
    }

    private void drawHeader(int px, int py, int pw, int mouseX, int mouseY) {
        Draw.regularPolygon(px + 22, py + 20, 8f, 6, 0xFFFFFFFF, 1.3f);
        Draw.circle(px + 22, py + 20, 2.4f, 0xFFFFFFFF, 12);

        Draw.scaledText(this.fontRendererObj, "KKCLIENT", px + 36, py + 13, 0xFFFFFFFF, 1.15f);
        String section = "MODS";
        TextRenderer.draw(this.fontRendererObj, section,
                px + 36 + (int) (this.fontRendererObj.getStringWidth("KKCLIENT") * 1.15f) + 8,
                py + 16, 0xFF6F707A, true);

        String hint = "RIGHT SHIFT TO CLOSE";
        TextRenderer.draw(this.fontRendererObj, hint,
                px + pw - 34 - this.fontRendererObj.getStringWidth(hint), py + 16,
                0xFF5F606A, true);

        int closeX = px + pw - 20;
        int closeY = py + 16;
        boolean closeHover = Math.abs(mouseX - closeX) <= 8 && Math.abs(mouseY - closeY) <= 8;
        Draw.line(closeX - 4, closeY - 4, closeX + 4, closeY + 4,
                closeHover ? 0xFFFFFFFF : 0xFF8B8C96, 1.4f);
        Draw.line(closeX + 4, closeY - 4, closeX - 4, closeY + 4,
                closeHover ? 0xFFFFFFFF : 0xFF8B8C96, 1.4f);
    }

    private void drawTabs(int px, int py, int pw, int mouseX, int mouseY) {
        int x = px + 14;
        int y = tabsY();
        for (int i = 0; i < TAB_LABELS.length; i++) {
            String label = TAB_LABELS[i];
            int width = this.fontRendererObj.getStringWidth(label) + 16;
            boolean active = TAB_CATEGORIES[i].equalsIgnoreCase(this.category);
            boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + 18;
            if (active) {
                Draw.roundedRect(x, y, width, 18, 3f, 0xFFFFFFFF);
            } else {
                Draw.roundedRect(x, y, width, 18, 3f, hovered ? 0x26FFFFFF : 0x12FFFFFF);
            }
            TextRenderer.draw(this.fontRendererObj, label,
                    x + (width - this.fontRendererObj.getStringWidth(label)) / 2f, y + 5f,
                    active ? 0xFF101216 : (hovered ? 0xFFE6E6EA : 0xFF9B9CA6), true);
            x += width + 5;
        }

        if (showSearch()) {
            int sx = searchX();
            int sy = searchY();
            Draw.roundedRect(sx, sy, searchWidth(), 18, 3f,
                    this.searchFocused ? 0x2EFFFFFF : 0x12FFFFFF);
            if (this.searchFocused) {
                Draw.roundedRect(sx, sy, searchWidth(), 18, 3f, 0x00000000);
                Draw.line(sx, sy + 17, sx + searchWidth(), sy + 17, 0x99FFFFFF, 1f);
            }
            String shown = this.search;
            int color = 0xFFE8E8EC;
            if (shown.isEmpty() && !this.searchFocused) {
                shown = "Search modules";
                color = 0xFF686974;
            }
            String fitted = fit(shown, searchWidth() - 12);
            TextRenderer.draw(this.fontRendererObj, fitted, sx + 6f, sy + 5f, color, true);
            if (this.searchFocused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                int caret = sx + 6 + this.fontRendererObj.getStringWidth(fitted);
                Draw.rect(caret, sy + 4, 1, 10, 0xFFE8E8EC);
            }
        }
    }

    private void drawGrid(int mouseX, int mouseY) {
        int gx = gridX();
        int gy = gridY();
        int gw = gridWidth();
        int gh = gridHeight();
        int cols = columns();
        int cardW = cardWidth();
        List<Module> modules = visibleModules();

        clampScroll();
        beginScissor(gx, gy, gw, gh);
        try {
            for (int i = 0; i < modules.size(); i++) {
                int col = i % cols;
                int row = i / cols;
                int x = gx + col * (cardW + CARD_GAP);
                int y = gy + row * (CARD_HEIGHT + CARD_GAP) - this.scroll;
                if (y + CARD_HEIGHT < gy || y > gy + gh) {
                    continue;
                }
                boolean hovered = mouseX >= x && mouseX < x + cardW
                        && mouseY >= Math.max(y, gy) && mouseY < Math.min(y + CARD_HEIGHT, gy + gh);
                drawCard(modules.get(i), x, y, cardW, hovered);
            }
        } finally {
            endScissor();
        }

        drawScrollbar(gx, gy, gw, gh);
    }

    private void drawCard(Module module, int x, int y, int width, boolean hovered) {
        int borderAlpha = module.isEnabled() ? 0x38 : (hovered ? 0x2A : 0x18);
        Draw.roundedRect(x, y, width, CARD_HEIGHT, 6.5f,
                (borderAlpha << 24) | 0x00FFFFFF);
        Draw.roundedRect(x + 1, y + 1, width - 2, CARD_HEIGHT - 2, 6f, 0xF20E1015);

        float cx = x + width / 2f;
        float iconY = y + 18f;
        Draw.circle(cx, iconY, 11f, hovered ? 0x22FFFFFF : 0x16FFFFFF, 24);
        drawIcon(module.getCategory(), cx, iconY);

        String name = fit(module.getName(), width - 14);
        TextRenderer.draw(this.fontRendererObj, name,
                cx - this.fontRendererObj.getStringWidth(name) / 2f, y + 33f,
                module.isEnabled() ? 0xFFFFFFFF : 0xFFD3D4DA, true);

        Draw.rect(x + 10, y + 45, width - 20, 1, 0x18FFFFFF);
        String tag = shortCategory(module.getCategory());
        Draw.scaledText(this.fontRendererObj, tag,
                cx - this.fontRendererObj.getStringWidth(tag) * 0.7f / 2f,
                y + 50, 0xFF777884, 0.7f);

        int barY = y + CARD_HEIGHT - 22;
        boolean on = module.isEnabled();
        Draw.roundedRect(x + 5, barY, width - 10, 17, 3f,
                on ? 0xFF2E9E4F : 0xFFB23E4C);
        if (hovered) {
            Draw.roundedRect(x + 5, barY, width - 10, 17, 3f, 0x14FFFFFF);
        }
        String status = on ? "ENABLED" : "DISABLED";
        TextRenderer.draw(this.fontRendererObj, status,
                cx - this.fontRendererObj.getStringWidth(status) / 2f, barY + 5f,
                0xFFFFFFFF, true);
    }

    private void drawIcon(String category, float cx, float cy) {
        int color = 0xFFEAEBF0;
        if (ModuleManager.CAT_HUD.equalsIgnoreCase(category)) {
            Draw.lineLoop(new float[]{cx - 7, cx + 7, cx + 7, cx - 7},
                    new float[]{cy - 5, cy - 5, cy + 5, cy + 5}, color, 1.2f);
            Draw.rect(cx - 4, cy + 2, 5, 1, color);
        } else if (ModuleManager.CAT_PVP.equalsIgnoreCase(category)) {
            Draw.rect(cx - 0.5f, cy - 6, 1, 12, color);
            Draw.rect(cx - 6, cy - 0.5f, 12, 1, color);
            Draw.circle(cx, cy, 1.5f, color, 10);
        } else if (ModuleManager.CAT_PERFORMANCE.equalsIgnoreCase(category)) {
            Draw.rect(cx - 7, cy + 2, 3, 5, color);
            Draw.rect(cx - 1.5f, cy - 2, 3, 9, color);
            Draw.rect(cx + 4, cy - 6, 3, 13, color);
        } else if (ModuleManager.CAT_UTILITY.equalsIgnoreCase(category)) {
            Draw.line(cx, cy - 7, cx, cy - 4, color, 1.3f);
            Draw.line(cx, cy + 4, cx, cy + 7, color, 1.3f);
            Draw.line(cx - 7, cy, cx - 4, cy, color, 1.3f);
            Draw.line(cx + 4, cy, cx + 7, cy, color, 1.3f);
            Draw.circle(cx, cy, 2.6f, color, 16);
        } else {
            Draw.polygon(new float[]{cx, cx + 6, cx, cx - 6},
                    new float[]{cy - 7, cy, cy + 7, cy}, color);
            Draw.circle(cx, cy, 1.4f, 0xFF0E1015, 10);
        }
    }

    private void drawScrollbar(int gx, int gy, int gw, int gh) {
        int max = maxScroll();
        if (max <= 0) {
            return;
        }
        int x = gx + gw + 4;
        Draw.roundedRect(x, gy, 2, gh, 1f, 0x16FFFFFF);
        int thumbHeight = Math.max(20, (int) (gh * (gh / (float) contentHeight())));
        int thumbY = gy + (int) ((gh - thumbHeight) * (this.scroll / (float) max));
        Draw.roundedRect(x, thumbY, 2, thumbHeight, 1f, 0x99FFFFFF);
    }

    private int footerY() {
        return panelY() + panelHeight() - FOOTER_HEIGHT;
    }

    private int footerButtonWidth(String label) {
        return this.fontRendererObj.getStringWidth(label) + 14;
    }

    private int skinButtonX() {
        return panelX() + panelWidth() - 14 - footerButtonWidth("SKIN");
    }

    private int hudButtonX() {
        return skinButtonX() - 6 - footerButtonWidth("HUD");
    }

    private void drawFooter(int px, int py, int pw, int ph, int mouseX, int mouseY) {
        int y = footerY();
        Draw.rect(px + 1, y - 4, pw - 2, 1, 0x18FFFFFF);
        String left = visibleModules().size() + " modules  /  " + countEnabled() + " on";
        TextRenderer.draw(this.fontRendererObj, left, px + 14f, y + 4f, 0xFF5F606A, true);
        String version = "v" + KKClient.VERSION;
        TextRenderer.draw(this.fontRendererObj, version,
                px + pw / 2f - this.fontRendererObj.getStringWidth(version) / 2f, y + 4f,
                0xFF4A4B54, true);
        drawFooterButton(hudButtonX(), y, "HUD", mouseX, mouseY);
        drawFooterButton(skinButtonX(), y, "SKIN", mouseX, mouseY);
    }

    private void drawFooterButton(int x, int y, String label, int mouseX, int mouseY) {
        int width = footerButtonWidth(label);
        boolean hovered = mouseX >= x && mouseX < x + width
                && mouseY >= y && mouseY < y + 15;
        Draw.roundedRect(x, y, width, 15, 3f, hovered ? 0x30FFFFFF : 0x18FFFFFF);
        TextRenderer.draw(this.fontRendererObj, label,
                x + (width - this.fontRendererObj.getStringWidth(label)) / 2f,
                y + 4f, hovered ? 0xFFFFFFFF : 0xFFB9BAC3, true);
    }

    private boolean footerButtonClicked(int mouseX, int mouseY) {
        int y = footerY();
        if (mouseY < y || mouseY >= y + 15) {
            return false;
        }
        int hudX = hudButtonX();
        if (mouseX >= hudX && mouseX < hudX + footerButtonWidth("HUD")) {
            this.mc.displayGuiScreen(new HudEditorScreen(this));
            return true;
        }
        int skinX = skinButtonX();
        if (mouseX >= skinX && mouseX < skinX + footerButtonWidth("SKIN")) {
            this.mc.displayGuiScreen(new KKSkinScreen(this));
            return true;
        }
        return false;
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

    private void beginScissor(int x, int y, int width, int height) {
        ScaledResolution resolution = new ScaledResolution(this.mc);
        int scale = Math.max(1, resolution.getScaleFactor());
        int w = Math.max(0, width);
        int h = Math.max(0, height);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * scale, this.mc.displayHeight - (y + h) * scale,
                w * scale, h * scale);
    }

    private void endScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private static String shortCategory(String category) {
        if (ModuleManager.CAT_HUD.equalsIgnoreCase(category)) {
            return "HUD";
        }
        if (ModuleManager.CAT_PVP.equalsIgnoreCase(category)) {
            return "PVP";
        }
        if (ModuleManager.CAT_PERFORMANCE.equalsIgnoreCase(category)) {
            return "PERF";
        }
        if (ModuleManager.CAT_UTILITY.equalsIgnoreCase(category)) {
            return "UTIL";
        }
        if (ModuleManager.CAT_COSMETICS.equalsIgnoreCase(category)) {
            return "COSM";
        }
        return category == null ? "" : category.toUpperCase();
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
        int ph = panelHeight();

        // Clicking anywhere outside the search field drops focus, so typing
        // cannot silently keep filtering after a tab or card was clicked.
        this.searchFocused = false;

        if (footerButtonClicked(mouseX, mouseY)) {
            return;
        }

        if (mouseX >= px + pw - 30 && mouseX <= px + pw - 10
                && mouseY >= py + 8 && mouseY <= py + 28) {
            close();
            return;
        }

        if (showSearch()) {
            int sx = searchX();
            int sy = searchY();
            if (mouseX >= sx && mouseX < sx + searchWidth()
                    && mouseY >= sy && mouseY < sy + 18) {
                this.searchFocused = true;
                return;
            }
        }

        int x = px + 14;
        for (int i = 0; i < TAB_LABELS.length; i++) {
            int width = this.fontRendererObj.getStringWidth(TAB_LABELS[i]) + 16;
            if (mouseX >= x && mouseX < x + width && mouseY >= tabsY() && mouseY < tabsY() + 18) {
                this.category = TAB_CATEGORIES[i];
                this.scroll = 0;
                this.search = "";
                this.searchFocused = false;
                return;
            }
            x += width + 5;
        }

        int gx = gridX();
        int gy = gridY();
        if (mouseX >= gx && mouseX < gx + gridWidth()
                && mouseY >= gy && mouseY < gy + gridHeight()) {
            int cols = columns();
            int cardW = cardWidth();
            int col = (mouseX - gx) / (cardW + CARD_GAP);
            int row = (mouseY - gy + this.scroll) / (CARD_HEIGHT + CARD_GAP);
            int cellX = gx + col * (cardW + CARD_GAP);
            int cellY = gy + row * (CARD_HEIGHT + CARD_GAP) - this.scroll;
            if (col >= 0 && col < cols && mouseX >= cellX && mouseX < cellX + cardW
                    && mouseY >= cellY && mouseY < cellY + CARD_HEIGHT) {
                int index = row * cols + col;
                List<Module> modules = visibleModules();
                if (index >= 0 && index < modules.size()) {
                    ModuleManager.toggle(modules.get(index).getId());
                    return;
                }
            }
            return;
        }

        this.searchFocused = false;
        if (mouseX < px || mouseX >= px + pw || mouseY < py || mouseY >= py + ph) {
            close();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            this.scroll -= Integer.signum(wheel) * 30;
            clampScroll();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close();
            return;
        }
        if (this.searchFocused) {
            if (keyCode == Keyboard.KEY_BACK && !this.search.isEmpty()) {
                this.search = this.search.substring(0, this.search.length() - 1);
                this.scroll = 0;
                return;
            }
            if (keyCode == Keyboard.KEY_RETURN) {
                this.searchFocused = false;
                return;
            }
            if (typedChar >= 32 && typedChar != 127 && this.search.length() < 24) {
                this.search += typedChar;
                this.scroll = 0;
            }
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
