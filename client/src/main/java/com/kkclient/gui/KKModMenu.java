package com.kkclient.gui;

import com.kkclient.KKClient;
import com.kkclient.module.Module;
import com.kkclient.module.ModuleManager;
import com.kkclient.ui.Draw;
import com.kkclient.ui.ModuleIcons;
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
 * KKclient module browser, opened with Right Shift.
 *
 * A left sidebar switches category, the header owns the live search field, and
 * the content area is a responsive card grid. Every card has an original
 * pixel-art icon, a short description and an animated toggle switch. All
 * drawing is clipped to the grid and all click geometry follows the same
 * layout helpers, so it keeps working at any window size or GUI scale.
 */
public class KKModMenu extends GuiScreen {

    private static final int CARD_HEIGHT = 68;
    private static final int CARD_GAP = 7;
    private static final int FOOTER_HEIGHT = 16;
    private static final int HEADER_HEIGHT = 42;
    private static final int SIDEBAR_ROW = 25;
    private static final int SIDEBAR_GAP = 3;
    private static final int COMPACT_COLS = 4;
    private static final int COMPACT_ROWS = 2;
    private static final int TAB_HEIGHT = 17;
    private static final int TAB_GAP = 3;

    private static final String[] SIDEBAR_LABELS = {
            "ALL", "HUD", "PVP", "MOVE", "RENDER", "PERF", "UTIL", "COSM"
    };
    private static final String[] SIDEBAR_CATEGORIES = {
            ModuleManager.CAT_ALL, ModuleManager.CAT_HUD, ModuleManager.CAT_PVP,
            ModuleManager.CAT_MOVEMENT, ModuleManager.CAT_RENDER,
            ModuleManager.CAT_PERFORMANCE, ModuleManager.CAT_UTILITY,
            ModuleManager.CAT_COSMETICS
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
        return Math.min(this.width - 16, 720);
    }

    private int panelHeight() {
        return Math.min(this.height - 16, 450);
    }

    private int panelX() {
        return (this.width - panelWidth()) / 2;
    }

    private int panelY() {
        return (this.height - panelHeight()) / 2;
    }

    /** Short windows use a two-row tab bar instead of the tall sidebar. */
    private boolean compact() {
        return panelHeight() < 300;
    }

    private int sidebarWidth() {
        if (compact()) {
            return 0;
        }
        return panelWidth() >= 520 ? 104 : 76;
    }

    private int sidebarX() {
        return panelX() + 8;
    }

    private int sidebarY() {
        return panelY() + HEADER_HEIGHT + 8;
    }

    private int tabBarX() {
        return panelX() + 8;
    }

    private int tabBarY() {
        return panelY() + HEADER_HEIGHT + 6;
    }

    private int tabWidth() {
        return Math.max(24, (panelWidth() - 16 - (COMPACT_COLS - 1) * TAB_GAP)
                / COMPACT_COLS);
    }

    private int tabBarHeight() {
        return COMPACT_ROWS * TAB_HEIGHT + (COMPACT_ROWS - 1) * TAB_GAP;
    }

    private int gridX() {
        return compact() ? panelX() + 8 : panelX() + sidebarWidth() + 8;
    }

    private int gridY() {
        return compact() ? tabBarY() + tabBarHeight() + 6
                : panelY() + HEADER_HEIGHT + 8;
    }

    private int gridWidth() {
        return compact() ? panelWidth() - 16
                : panelWidth() - sidebarWidth() - 20;
    }

    private int gridHeight() {
        if (compact()) {
            int bottom = panelY() + panelHeight() - FOOTER_HEIGHT - 4;
            return Math.max(24, bottom - gridY());
        }
        return panelHeight() - HEADER_HEIGHT - FOOTER_HEIGHT - 14;
    }

    private boolean showSearch() {
        return true;
    }

    private int searchWidth() {
        int right = panelX() + panelWidth() - 30;
        return Math.max(70, right - searchX());
    }

    private int searchX() {
        // Keep the field clear of the wordmark and the close button.
        int preferred = panelX() + 136;
        int limit = panelX() + panelWidth() - 100;
        return Math.max(gridX(), Math.min(preferred, limit));
    }

    private int searchY() {
        return panelY() + 12;
    }

    private int columns() {
        int width = gridWidth();
        if (width >= 470) {
            return 3;
        }
        return width >= 290 ? 2 : 1;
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

    private static int accent(String category) {
        if (ModuleManager.CAT_HUD.equalsIgnoreCase(category)) {
            return 0xFF5B8DEF;
        }
        if (ModuleManager.CAT_PVP.equalsIgnoreCase(category)) {
            return 0xFFE05B5B;
        }
        if (ModuleManager.CAT_MOVEMENT.equalsIgnoreCase(category)) {
            return 0xFF39D98A;
        }
        if (ModuleManager.CAT_RENDER.equalsIgnoreCase(category)) {
            return 0xFFB07CFF;
        }
        if (ModuleManager.CAT_PERFORMANCE.equalsIgnoreCase(category)) {
            return 0xFFFFB020;
        }
        if (ModuleManager.CAT_UTILITY.equalsIgnoreCase(category)) {
            return 0xFF38C7D4;
        }
        if (ModuleManager.CAT_COSMETICS.equalsIgnoreCase(category)) {
            return 0xFFF06FB0;
        }
        return 0xFFE9E9EF;
    }

    // ------------------------------------------------------------------ render

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        int px = panelX();
        int py = panelY();
        int pw = panelWidth();
        int ph = panelHeight();

        Draw.rect(0, 0, this.width, this.height, 0xD0060709);
        Draw.circle(px + pw / 2f, py + ph / 2f, Math.min(this.width, this.height) * 0.52f,
                0x08FFFFFF, 48);
        Draw.roundedRect(px - 1, py - 1, pw + 2, ph + 2, 11f, 0x2AFFFFFF);
        Draw.roundedRect(px, py, pw, ph, 10f, 0xFC0D0F13);

        drawHeader(px, py, pw, mouseX, mouseY);
        drawSidebar(px, py, mouseX, mouseY);
        drawGrid(mouseX, mouseY);
        drawFooter(px, py, pw, ph, mouseX, mouseY);
    }

    private void drawHeader(int px, int py, int pw, int mouseX, int mouseY) {
        Draw.regularPolygon(px + 22, py + 21, 8f, 6, 0xFFFFFFFF, 1.3f);
        Draw.circle(px + 22, py + 21, 2.4f, 0xFFFFFFFF, 12);

        if (pw >= 300) {
            Draw.scaledText(this.fontRendererObj, "KKCLIENT", px + 36, py + 13,
                    0xFFFFFFFF, 1.15f);
            TextRenderer.draw(this.fontRendererObj, "MODS",
                    px + 36 + (int) (this.fontRendererObj.getStringWidth("KKCLIENT") * 1.15f) + 8,
                    py + 16, 0xFF747680, true);
        }

        if (showSearch()) {
            int sx = searchX();
            int sy = searchY();
            Draw.roundedRect(sx, sy, searchWidth(), 18, 4f,
                    this.searchFocused ? 0x2EFFFFFF : 0x12FFFFFF);
            if (this.searchFocused) {
                Draw.line(sx + 4, sy + 17, sx + searchWidth() - 4, sy + 17,
                        0x99FFFFFF, 1f);
            }
            String shown = this.search;
            int color = 0xFFE8E8EC;
            if (shown.isEmpty() && !this.searchFocused) {
                shown = "Search modules...";
                color = 0xFF686974;
            }
            String fitted = fit(shown, searchWidth() - 12);
            TextRenderer.draw(this.fontRendererObj, fitted, sx + 6f, sy + 5f, color, true);
            if (this.searchFocused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                int caret = sx + 6 + this.fontRendererObj.getStringWidth(fitted);
                Draw.rect(caret, sy + 4, 1, 10, 0xFFE8E8EC);
            }
        }

        int closeX = px + pw - 20;
        int closeY = py + 21;
        boolean closeHover = Math.abs(mouseX - closeX) <= 9 && Math.abs(mouseY - closeY) <= 9;
        Draw.circle(closeX, closeY, 8f, closeHover ? 0x22FFFFFF : 0x0EFFFFFF, 20);
        Draw.line(closeX - 4, closeY - 4, closeX + 4, closeY + 4,
                closeHover ? 0xFFFFFFFF : 0xFF8B8C96, 1.4f);
        Draw.line(closeX + 4, closeY - 4, closeX - 4, closeY + 4,
                closeHover ? 0xFFFFFFFF : 0xFF8B8C96, 1.4f);
    }

    private void drawSidebar(int px, int py, int mouseX, int mouseY) {
        if (compact()) {
            drawTabs(mouseX, mouseY);
            return;
        }
        Draw.rect(px + sidebarWidth(), py + HEADER_HEIGHT, 1,
                panelHeight() - HEADER_HEIGHT - 1, 0x16FFFFFF);
        int x = sidebarX();
        int y = sidebarY();
        int width = sidebarWidth() - 16;
        for (int i = 0; i < SIDEBAR_LABELS.length; i++) {
            String label = SIDEBAR_LABELS[i];
            String value = SIDEBAR_CATEGORIES[i];
            boolean active = value.equalsIgnoreCase(this.category);
            boolean hovered = mouseX >= x && mouseX < x + width
                    && mouseY >= y && mouseY < y + SIDEBAR_ROW;
            if (active) {
                Draw.roundedRect(x, y, width, SIDEBAR_ROW, 4f, 0x1FFFFFFF);
                Draw.roundedRect(x, y + 4, 2.5f, SIDEBAR_ROW - 8, 1.2f,
                        accent(value));
            } else if (hovered) {
                Draw.roundedRect(x, y, width, SIDEBAR_ROW, 4f, 0x10FFFFFF);
            }
            int iconColor = active ? accent(value) : (hovered ? 0xFFD4D5DC : 0xFF7C7E88);
            ModuleIcons.draw(ModuleIcons.forCategory(value),
                    x + 14f, y + SIDEBAR_ROW / 2f, 12f, iconColor);
            String fitted = fit(label, width - 30);
            TextRenderer.draw(this.fontRendererObj, fitted, x + 27f, y + 8.5f,
                    active ? 0xFFFFFFFF : (hovered ? 0xFFD4D5DC : 0xFF8E909A), true);
            y += SIDEBAR_ROW + SIDEBAR_GAP;
        }
    }

    /** Compact category bar used when the window is too short for the sidebar. */
    private void drawTabs(int mouseX, int mouseY) {
        int x0 = tabBarX();
        int y0 = tabBarY();
        int width = tabWidth();
        for (int i = 0; i < SIDEBAR_LABELS.length; i++) {
            int col = i % COMPACT_COLS;
            int row = i / COMPACT_COLS;
            int x = x0 + col * (width + TAB_GAP);
            int y = y0 + row * (TAB_HEIGHT + TAB_GAP);
            String value = SIDEBAR_CATEGORIES[i];
            boolean active = value.equalsIgnoreCase(this.category);
            boolean hovered = mouseX >= x && mouseX < x + width
                    && mouseY >= y && mouseY < y + TAB_HEIGHT;
            Draw.roundedRect(x, y, width, TAB_HEIGHT, 3.5f,
                    active ? 0x28FFFFFF : hovered ? 0x14FFFFFF : 0x0CFFFFFF);
            if (active) {
                Draw.roundedRect(x + 3, y + TAB_HEIGHT - 2, width - 6, 2, 1f,
                        accent(value));
            }
            ModuleIcons.draw(ModuleIcons.forCategory(value),
                    x + 9f, y + TAB_HEIGHT / 2f, 9f,
                    active ? accent(value) : 0xFF8E909A);
            String label = fit(SIDEBAR_LABELS[i], width - 19);
            TextRenderer.draw(this.fontRendererObj, label, x + 16f, y + 5f,
                    active ? 0xFFFFFFFF : (hovered ? 0xFFD4D5DC : 0xFF9A9CA6), true);
        }
    }

    /** Handles a click on the compact tab bar; false when the click missed. */
    private boolean clickTab(int mouseX, int mouseY) {
        int x0 = tabBarX();
        int y0 = tabBarY();
        int width = tabWidth();
        for (int i = 0; i < SIDEBAR_CATEGORIES.length; i++) {
            int col = i % COMPACT_COLS;
            int row = i / COMPACT_COLS;
            int x = x0 + col * (width + TAB_GAP);
            int y = y0 + row * (TAB_HEIGHT + TAB_GAP);
            if (mouseX >= x && mouseX < x + width
                    && mouseY >= y && mouseY < y + TAB_HEIGHT) {
                this.category = SIDEBAR_CATEGORIES[i];
                this.scroll = 0;
                this.search = "";
                this.searchFocused = false;
                return true;
            }
        }
        return false;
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
                        && mouseY >= Math.max(y, gy)
                        && mouseY < Math.min(y + CARD_HEIGHT, gy + gh);
                drawCard(modules.get(i), x, y, cardW, hovered);
            }
        } finally {
            endScissor();
        }

        if (modules.isEmpty()) {
            String empty = this.search.isEmpty() ? "No modules in this category."
                    : "No modules match \"" + this.search + "\".";
            TextRenderer.draw(this.fontRendererObj, fit(empty, gw - 20),
                    gx + 8f, gy + 14f, 0xFF6F717B, true);
        }
        drawScrollbar(gx, gy, gw, gh);
    }

    private void drawCard(Module module, int x, int y, int width, boolean hovered) {
        int accent = accent(module.getCategory());
        boolean on = module.isEnabled();
        int border = on ? (accent & 0x00FFFFFF) | 0x55000000
                : (hovered ? 0x2AFFFFFF : 0x16FFFFFF);
        Draw.roundedRect(x, y, width, CARD_HEIGHT, 6.5f, border);
        Draw.roundedRect(x + 1, y + 1, width - 2, CARD_HEIGHT - 2, 6f,
                hovered ? 0xF4161920 : 0xF20E1015);
        // Category colour strip on the left edge.
        Draw.roundedRect(x + 1, y + 7, 2.5f, CARD_HEIGHT - 14, 1.2f,
                on ? accent : (accent & 0x00FFFFFF) | 0x66000000);

        float iconCx = x + 24f;
        float iconCy = y + 22f;
        Draw.roundedRect(x + 10, y + 8, 28, 28, 6f,
                (accent & 0x00FFFFFF) | (on ? 0x33 : hovered ? 0x22 : 0x14) << 24);
        ModuleIcons.draw(ModuleIcons.forModule(module.getId(), module.getCategory()),
                iconCx, iconCy, 17f, on ? accent : 0xFFB9BAC4);

        int textX = x + 44;
        int textWidth = width - 96;
        String name = fit(module.getName(), textWidth);
        TextRenderer.draw(this.fontRendererObj, name, textX, y + 9f,
                on ? 0xFFFFFFFF : 0xFFD6D7DD, true);

        String description = fitScaled(module.getDescription(), textWidth, 0.7f);
        Draw.scaledText(this.fontRendererObj, description, textX, y + 23f,
                0xFF8A8C96, 0.7f);

        String tag = shortCategory(module.getCategory());
        Draw.scaledText(this.fontRendererObj, tag, textX, y + 40f,
                (accent & 0x00FFFFFF) | 0xCC000000, 0.62f);

        drawSwitch(x + width - 38, y + 9, on, hovered, accent);
        String state = on ? "ON" : "OFF";
        Draw.scaledText(this.fontRendererObj, state, x + width - 38, y + 25f,
                on ? accent : 0xFF6F717B, 0.6f);
    }

    private void drawSwitch(int x, int y, boolean on, boolean hovered, int accent) {
        Draw.roundedRect(x, y, 26, 12, 6f,
                on ? accent : (hovered ? 0x33FFFFFF : 0x22FFFFFF));
        float knobX = on ? x + 20f : x + 6f;
        Draw.circle(knobX, y + 6f, 4.2f, on ? 0xFFFFFFFF : 0xFFB9BAC4, 16);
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
        return this.fontRendererObj.getStringWidth(label) + 16;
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
        Draw.roundedRect(x, y, width, 15, 3.5f, hovered ? 0x30FFFFFF : 0x18FFFFFF);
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
        if (ModuleManager.CAT_MOVEMENT.equalsIgnoreCase(category)) {
            return "MOVE";
        }
        if (ModuleManager.CAT_RENDER.equalsIgnoreCase(category)) {
            return "RENDER";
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

    private String fitScaled(String text, int maxWidth, float scale) {
        return fit(text, Math.max(8, (int) (maxWidth / scale)));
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

        this.searchFocused = false;

        if (footerButtonClicked(mouseX, mouseY)) {
            return;
        }

        if (mouseX >= px + pw - 30 && mouseX <= px + pw - 10
                && mouseY >= py + 11 && mouseY <= py + 31) {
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

        if (compact()) {
            if (clickTab(mouseX, mouseY)) {
                return;
            }
        } else {
            int sx = sidebarX();
            int sy = sidebarY();
            int sw = sidebarWidth() - 16;
            for (int i = 0; i < SIDEBAR_CATEGORIES.length; i++) {
                int rowY = sy + i * (SIDEBAR_ROW + SIDEBAR_GAP);
                if (mouseX >= sx && mouseX < sx + sw
                        && mouseY >= rowY && mouseY < rowY + SIDEBAR_ROW) {
                    this.category = SIDEBAR_CATEGORIES[i];
                    this.scroll = 0;
                    this.search = "";
                    this.searchFocused = false;
                    return;
                }
            }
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
            this.scroll -= Integer.signum(wheel) * 34;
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
