package com.kkclient.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Flat, monochrome button with a short (~150 ms) hover animation.
 *
 * {@link #drawStyled(Minecraft, GuiButton, int, int)} is also used by the
 * GuiButton mixin so every vanilla menu button shares the same look.
 */
public class KKButton extends GuiButton {

    private static final Map<GuiButton, Float> HOVER = new WeakHashMap<GuiButton, Float>();
    private static final Map<Class<?>, Boolean> CUSTOM_DRAG = new WeakHashMap<Class<?>, Boolean>();
    private static final long FRAME_MS = 16L;

    private float hover = 0f;
    private long lastUpdate = System.currentTimeMillis();

    public KKButton(int id, int x, int y, int width, int height, String text) {
        super(id, x, y, width, height, text);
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
        paint(mc, this, this.hover);
    }

    /**
     * True when a button class overrides {@code mouseDragged}. Vanilla draws
     * sliders and volume controls from inside {@code GuiButton.drawButton}
     * (it calls {@code mouseDragged} there), so those buttons must keep the
     * vanilla method instead of being replaced by the flat button painter.
     */
    public static boolean hasCustomDrag(GuiButton button) {
        Class<?> type = button.getClass();
        Boolean cached = CUSTOM_DRAG.get(type);
        if (cached == null) {
            boolean custom = false;
            try {
                java.lang.reflect.Method method = type.getDeclaredMethod(
                        "mouseDragged", Minecraft.class, int.class, int.class);
                custom = method.getDeclaringClass() != GuiButton.class;
            } catch (NoSuchMethodException ignored) {
                // No override in this class.
            }
            cached = Boolean.valueOf(custom);
            CUSTOM_DRAG.put(type, cached);
        }
        return cached.booleanValue();
    }

    /**
     * Draws any vanilla button in the KKclient style. Uses a weak per-button
     * map so hover smoothing works without touching the vanilla button class.
     */
    public static void drawStyled(Minecraft mc, GuiButton button, int mouseX, int mouseY) {
        if (!button.visible) {
            return;
        }
        boolean hovered = button.enabled && mouseX >= button.xPosition && mouseY >= button.yPosition
                && mouseX < button.xPosition + button.width && mouseY < button.yPosition + button.height;

        Float previous = HOVER.get(button);
        float amount = previous == null ? 0f : previous;
        amount += ((hovered ? 1f : 0f) - amount) * (FRAME_MS / 150f);
        HOVER.put(button, amount);

        paint(mc, button, amount);
    }

    private static void paint(Minecraft mc, GuiButton button, float amount) {
        int borderAlpha = (int) (Draw.lerp(0.10f, 0.38f, amount) * 255);
        Draw.roundedRect(button.xPosition, button.yPosition, button.width, button.height,
                3.5f, Draw.color(255, 255, 255, borderAlpha));

        int fillAlpha = (int) (Draw.lerp(0.88f, 0.94f, amount) * 255);
        Draw.roundedRect(button.xPosition + 1, button.yPosition + 1,
                button.width - 2, button.height - 2, 3f, Draw.color(14, 16, 21, fillAlpha));

        int overlayAlpha = (int) (Draw.lerp(0.015f, 0.075f, amount) * 255);
        Draw.roundedRect(button.xPosition + 1, button.yPosition + 1,
                button.width - 2, button.height - 2, 3f, Draw.color(255, 255, 255, overlayAlpha));

        int textColor;
        if (!button.enabled) {
            textColor = 0xFF62626C;
        } else if (amount > 0.45f) {
            textColor = 0xFFFFFFFF;
        } else {
            textColor = 0xFFD5D5DC;
        }
        int textWidth = mc.fontRendererObj.getStringWidth(button.displayString);
        TextRenderer.draw(mc.fontRendererObj, button.displayString,
                button.xPosition + (button.width - textWidth) / 2f,
                button.yPosition + (button.height - 8) / 2f,
                textColor, true);
    }
}
