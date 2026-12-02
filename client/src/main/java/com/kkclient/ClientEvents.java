package com.kkclient;

import com.kkclient.gui.KKModMenu;
import com.kkclient.module.ModuleManager;
import com.kkclient.ui.KKMainMenu;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Global keyboard / mouse / tick handling for KKclient.
 *
 * Right Shift opens the mod menu both in game and on the custom title screen.
 */
public final class ClientEvents {

    private static final Deque<Long> CLICKS = new ArrayDeque<Long>();

    private boolean rightShiftDown;
    private float savedGamma = Float.NaN;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();

        boolean down = Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        if (down && !this.rightShiftDown) {
            toggleModMenu(mc);
        }
        this.rightShiftDown = down;

        updateFullBright(mc);

        if (mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (ModuleManager.isEnabled("togglesprint")
                && mc.currentScreen == null
                && !mc.thePlayer.isSneaking()
                && mc.thePlayer.movementInput != null
                && mc.thePlayer.movementInput.moveForward > 0f) {
            mc.thePlayer.setSprinting(true);
        }
    }

    @SubscribeEvent
    public void onMouseInput(InputEvent.MouseInputEvent event) {
        if (Mouse.getEventButton() == 0 && Mouse.getEventButtonState()) {
            CLICKS.addLast(Long.valueOf(System.currentTimeMillis()));
        }
    }

    /** Left clicks in the last second, used by the CPS HUD. */
    public static int clicksPerSecond() {
        long cutoff = System.currentTimeMillis() - 1000L;
        while (!CLICKS.isEmpty() && CLICKS.peekFirst().longValue() < cutoff) {
            CLICKS.removeFirst();
        }
        return CLICKS.size();
    }

    private void toggleModMenu(Minecraft mc) {
        if (mc.currentScreen instanceof KKModMenu) {
            KKModMenu menu = (KKModMenu) mc.currentScreen;
            mc.displayGuiScreen(menu.getParentScreen());
            return;
        }
        if (mc.currentScreen == null && mc.theWorld != null) {
            mc.displayGuiScreen(new KKModMenu(null));
            return;
        }
        if (mc.currentScreen instanceof KKMainMenu) {
            mc.displayGuiScreen(new KKModMenu(mc.currentScreen));
        }
    }

    private void updateFullBright(Minecraft mc) {
        boolean enabled = ModuleManager.isEnabled("fullbright");
        if (enabled) {
            if (Float.isNaN(this.savedGamma)) {
                this.savedGamma = mc.gameSettings.gammaSetting;
            }
            mc.gameSettings.gammaSetting = 100f;
        } else if (!Float.isNaN(this.savedGamma)) {
            mc.gameSettings.gammaSetting = this.savedGamma;
            this.savedGamma = Float.NaN;
        }
    }
}
