package com.kkclient;

import com.kkclient.cosmetic.Cosmetics;
import com.kkclient.gui.KKModMenu;
import com.kkclient.module.ModuleManager;
import com.kkclient.ui.KKButton;
import com.kkclient.ui.KKMainMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.storage.WorldInfo;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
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
 * Right Shift opens the mod menu both in game and on the title screen. The
 * pause menu also gets a small MODS button in case the key is rebound.
 */
public final class ClientEvents {

    private static final Deque<Long> CLICKS = new ArrayDeque<Long>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<Long>();
    private static final int MODS_BUTTON_ID = 9001;

    private static int combo;
    private static long lastHit;
    private static float lastReach;
    private static boolean sneakToggled;

    private boolean rightShiftDown;
    private boolean sneakKeyDown;
    private boolean copyKeyDown;
    private float savedGamma = Float.NaN;

    private int fontHookTicks;

    private boolean fpsBoostApplied;
    private int savedParticles;
    private int savedClouds;
    private int savedAmbientOcclusion;
    private int savedRenderDistance;
    private boolean savedFancyGraphics;
    private boolean savedEntityShadows;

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

        // Toggle Sneak uses the player's actual sneak key, so it keeps working
        // when the key is rebound. The Mixin applies the held state.
        int sneakKey = mc.gameSettings.keyBindSneak.getKeyCode();
        boolean sneakDown = sneakKey > 0 && Keyboard.isKeyDown(sneakKey);
        if (sneakDown && !this.sneakKeyDown && mc.currentScreen == null
                && ModuleManager.isEnabled("togglesneak")) {
            sneakToggled = !sneakToggled;
        }
        this.sneakKeyDown = sneakDown;
        if (!ModuleManager.isEnabled("togglesneak")) {
            sneakToggled = false;
        }

        Cosmetics.tick();

        // One-shot diagnostic: it tells support whether the font mixin really
        // applied in the running game.
        if (!FontHook.reported && mc.thePlayer != null && ++this.fontHookTicks >= 40) {
            FontHook.reported = true;
            KKClient.getLogger().info("Font atlas hook: {}",
                    FontHook.applied ? "active" : "NOT APPLIED");
        }

        updateFullBright(mc);
        updateFpsBoost(mc);

        if (combo > 0 && System.currentTimeMillis() - lastHit > 3000L) {
            combo = 0;
            lastReach = 0f;
        }

        if (mc.thePlayer == null || mc.theWorld == null) {
            this.copyKeyDown = false;
            return;
        }

        boolean copyDown = Keyboard.isKeyDown(Keyboard.KEY_K);
        if (copyDown && !this.copyKeyDown && mc.currentScreen == null
                && ModuleManager.isEnabled("copycoords")) {
            String coordinates = floor(mc.thePlayer.posX) + " "
                    + floor(mc.thePlayer.posY) + " " + floor(mc.thePlayer.posZ);
            GuiScreen.setClipboardString(coordinates);
            mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(
                    "[KKclient] Copied " + coordinates));
        }
        this.copyKeyDown = copyDown;

        if (ModuleManager.isEnabled("weatherchanger")) {
            WorldInfo info = mc.theWorld.getWorldInfo();
            if (info.isRaining()) {
                info.setRaining(false);
            }
            if (info.isThundering()) {
                info.setThundering(false);
            }
            mc.theWorld.setRainStrength(0f);
            mc.theWorld.setThunderStrength(0f);
        }

        if (ModuleManager.isEnabled("togglesprint")
                && mc.currentScreen == null
                && !mc.thePlayer.isSneaking()
                && mc.thePlayer.movementInput != null
                && mc.thePlayer.movementInput.moveForward > 0f) {
            mc.thePlayer.setSprinting(true);
        }
    }

    /** True while Toggle Sneak is holding the player in sneak mode. */
    public static boolean toggleSneakActive() {
        return sneakToggled;
    }

    private static int floor(double value) {
        int truncated = (int) value;
        return value < (double) truncated ? truncated - 1 : truncated;
    }

    @SubscribeEvent
    public void onMouseInput(InputEvent.MouseInputEvent event) {
        if (Mouse.getEventButtonState()) {
            if (Mouse.getEventButton() == 0) {
                CLICKS.addLast(Long.valueOf(System.currentTimeMillis()));
            } else if (Mouse.getEventButton() == 1) {
                RIGHT_CLICKS.addLast(Long.valueOf(System.currentTimeMillis()));
            }
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.entityPlayer == null || event.entityPlayer != mc.thePlayer
                || !event.entityPlayer.worldObj.isRemote) {
            return;
        }
        if (!(event.target instanceof EntityLivingBase)) {
            return;
        }
        combo++;
        lastHit = System.currentTimeMillis();
        lastReach = mc.thePlayer.getDistanceToEntity(event.target);
    }

    @SubscribeEvent
    public void onFogDensity(EntityViewRenderEvent.FogDensity event) {
        if (!ModuleManager.isEnabled("fogcustomizer")) {
            return;
        }
        event.density = 0.0001f;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (ModuleManager.isEnabled("fovchanger")) {
            event.setFOV(event.getFOV() * 1.25f);
        }
        if (ModuleManager.isEnabled("zoom") && mc.currentScreen == null
                && Keyboard.isKeyDown(Keyboard.KEY_C)) {
            event.setFOV(event.getFOV() * 0.30f);
        }
    }

    @SubscribeEvent
    public void onCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (ModuleManager.isEnabled("snaplook") && mc.currentScreen == null
                && Keyboard.isKeyDown(Keyboard.KEY_X)) {
            event.yaw += 180f;
        }
    }

    @SubscribeEvent
    public void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.gui instanceof GuiIngameMenu) && !(event.gui instanceof GuiMainMenu)) {
            return;
        }
        event.buttonList.add(new KKButton(MODS_BUTTON_ID, 5, event.gui.height - 27, 58, 20, "MODS"));
    }

    @SubscribeEvent
    public void onActionPerformed(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.button != null && event.button.id == MODS_BUTTON_ID) {
            Minecraft.getMinecraft().displayGuiScreen(new KKModMenu(event.gui));
            event.setCanceled(true);
        }
    }

    /** Left clicks in the last second, used by the CPS HUD. */
    public static int clicksPerSecond() {
        return countClicks(CLICKS);
    }

    /** Right clicks in the last second, used by the CPS HUD. */
    public static int rightClicksPerSecond() {
        return countClicks(RIGHT_CLICKS);
    }

    private static int countClicks(Deque<Long> clicks) {
        long cutoff = System.currentTimeMillis() - 1000L;
        while (!clicks.isEmpty() && clicks.peekFirst().longValue() < cutoff) {
            clicks.removeFirst();
        }
        return clicks.size();
    }

    public static int combo() {
        return combo;
    }

    public static float lastReach() {
        return lastReach;
    }

    private void toggleModMenu(Minecraft mc) {
        if (mc.currentScreen instanceof KKModMenu) {
            KKModMenu menu = (KKModMenu) mc.currentScreen;
            if (menu.isSearchFocused()) {
                // Right Shift is being used to type an uppercase character.
                return;
            }
            mc.displayGuiScreen(menu.getParentScreen());
            return;
        }
        if (mc.currentScreen == null && mc.theWorld != null) {
            mc.displayGuiScreen(new KKModMenu(null));
            return;
        }
        if (mc.currentScreen instanceof KKMainMenu
                || mc.currentScreen instanceof GuiMainMenu) {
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

    /**
     * One-click low-end preset. Saves the player's video settings the first
     * time it is enabled and restores them when it is switched off.
     */
    private void updateFpsBoost(Minecraft mc) {
        boolean enabled = ModuleManager.isEnabled("fpsboost")
                && mc.theWorld != null && mc.renderGlobal != null;
        if (enabled && !this.fpsBoostApplied) {
            this.savedParticles = mc.gameSettings.particleSetting;
            this.savedClouds = mc.gameSettings.clouds;
            this.savedAmbientOcclusion = mc.gameSettings.ambientOcclusion;
            this.savedRenderDistance = mc.gameSettings.renderDistanceChunks;
            this.savedFancyGraphics = mc.gameSettings.fancyGraphics;
            this.savedEntityShadows = mc.gameSettings.entityShadows;

            mc.gameSettings.particleSetting = 2;
            mc.gameSettings.clouds = 0;
            mc.gameSettings.ambientOcclusion = 0;
            mc.gameSettings.fancyGraphics = false;
            mc.gameSettings.entityShadows = false;
            if (this.savedRenderDistance > 4) {
                mc.gameSettings.renderDistanceChunks = 4;
            }
            this.fpsBoostApplied = true;
            try {
                mc.renderGlobal.loadRenderers();
            } catch (RuntimeException ignored) {
                // World may be changing; settings still apply to new chunks.
            }
        } else if (!enabled && this.fpsBoostApplied) {
            mc.gameSettings.particleSetting = this.savedParticles;
            mc.gameSettings.clouds = this.savedClouds;
            mc.gameSettings.ambientOcclusion = this.savedAmbientOcclusion;
            mc.gameSettings.renderDistanceChunks = this.savedRenderDistance;
            mc.gameSettings.fancyGraphics = this.savedFancyGraphics;
            mc.gameSettings.entityShadows = this.savedEntityShadows;
            this.fpsBoostApplied = false;
            try {
                mc.renderGlobal.loadRenderers();
            } catch (RuntimeException ignored) {
                // Ignore.
            }
        }
    }
}
