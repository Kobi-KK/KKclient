package com.kkclient;

import com.kkclient.cosmetic.Cosmetics;
import com.kkclient.gui.KKModMenu;
import com.kkclient.module.ModuleManager;
import com.kkclient.ui.KKButton;
import com.kkclient.ui.KKMainMenu;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MovementInput;
import net.minecraft.util.MovingObjectPosition;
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
    private boolean savedViewBobbing;
    private boolean savedAnaglyph;
    private boolean savedVsync;
    private int savedFramerate;
    private boolean savedUseVbo;
    private boolean savedSmoothCamera;

    private float savedStepHeight = -1f;
    private long lastRespawn;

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

        updateAntiBlind(mc);
        updateAutoRespawn(mc);
        updateMovement(mc);
        updateAutoTool(mc);
        updatePanic(mc);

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
        if (ModuleManager.isEnabled("autosword")) {
            int slot = bestSwordSlot(mc.thePlayer);
            if (slot >= 0) {
                mc.thePlayer.inventory.currentItem = slot;
            }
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

    private void updateAntiBlind(Minecraft mc) {
        if (ModuleManager.isEnabled("antiblind")) {
            mc.thePlayer.removePotionEffect(Potion.confusion.id);
            mc.thePlayer.removePotionEffect(Potion.blindness.id);
        }
    }

    private void updateAutoRespawn(Minecraft mc) {
        if (ModuleManager.isEnabled("autorespawn") && mc.thePlayer.getHealth() <= 0f
                && System.currentTimeMillis() - lastRespawn > 1000L) {
            lastRespawn = System.currentTimeMillis();
            mc.thePlayer.respawnPlayer();
        }
    }

    /**
     * Called from the movement-input mixin after vanilla has read the keys and
     * before the player moves, so Auto Walk and Safe Walk cannot be
     * overwritten by {@code updatePlayerMoveState()}.
     */
    public static void applyMovementInput(MovementInput input) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null) {
            return;
        }
        if (ModuleManager.isEnabled("autowalk") && !input.sneak) {
            input.moveForward = 1f;
        }
        if (ModuleManager.isEnabled("safewalk") && mc.thePlayer.onGround) {
            float forward = input.moveForward;
            float strafe = input.moveStrafe;
            if (forward == 0f && strafe == 0f) {
                return;
            }
            double yaw = Math.toRadians(mc.thePlayer.rotationYaw);
            double dx = -Math.sin(yaw) * forward + Math.cos(yaw) * strafe;
            double dz = Math.cos(yaw) * forward + Math.sin(yaw) * strafe;
            double length = Math.sqrt(dx * dx + dz * dz);
            if (length > 0.0001) {
                dx /= length;
                dz /= length;
            }
            double nextX = mc.thePlayer.posX + dx * 0.4;
            double nextZ = mc.thePlayer.posZ + dz * 0.4;
            if (mc.thePlayer.posY - Math.floor(mc.thePlayer.posY) < 0.12
                    && mc.theWorld.isAirBlock(
                    new BlockPos(nextX, mc.thePlayer.posY - 1.0, nextZ))) {
                input.moveForward = 0f;
                input.moveStrafe = 0f;
                mc.thePlayer.motionX = 0.0;
                mc.thePlayer.motionZ = 0.0;
            }
        }
    }

    private void updateMovement(Minecraft mc) {
        EntityPlayerSP player = mc.thePlayer;
        if (ModuleManager.isEnabled("step")) {
            if (savedStepHeight < 0f) {
                savedStepHeight = player.stepHeight;
            }
            player.stepHeight = 1.0f;
        } else if (savedStepHeight >= 0f) {
            player.stepHeight = savedStepHeight;
            savedStepHeight = -1f;
        }

        if (mc.currentScreen != null) {
            return;
        }
        if (ModuleManager.isEnabled("bunnyhop") && player.onGround
                && (player.movementInput.moveForward != 0f
                || player.movementInput.moveStrafe != 0f)) {
            player.jump();
        }
        if (ModuleManager.isEnabled("parkour") && player.onGround
                && player.movementInput.moveForward > 0f) {
            double parkourYaw = Math.toRadians(player.rotationYaw);
            double aheadX = player.posX - Math.sin(parkourYaw) * 0.35;
            double aheadZ = player.posZ + Math.cos(parkourYaw) * 0.35;
            BlockPos ahead = new BlockPos(aheadX, player.posY, aheadZ);
            if (mc.theWorld.isAirBlock(ahead) && mc.theWorld.isAirBlock(ahead.down())) {
                player.jump();
            }
        }
        if (ModuleManager.isEnabled("instantstop") && player.onGround
                && player.movementInput.moveForward == 0f
                && player.movementInput.moveStrafe == 0f) {
            player.motionX = 0.0;
            player.motionZ = 0.0;
        }
        if (ModuleManager.isEnabled("keepsprint")
                && System.currentTimeMillis() - lastHit < 150L
                && !player.isSneaking()
                && player.movementInput.moveForward > 0f) {
            player.setSprinting(true);
        }
    }

    private void updateAutoTool(Minecraft mc) {
        if (!ModuleManager.isEnabled("autotool") || mc.currentScreen != null
                || mc.objectMouseOver == null
                || mc.objectMouseOver.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
                || !mc.gameSettings.keyBindAttack.isKeyDown()) {
            return;
        }
        Block block = mc.theWorld.getBlockState(
                mc.objectMouseOver.getBlockPos()).getBlock();
        EntityPlayerSP player = mc.thePlayer;
        int bestSlot = -1;
        float bestSpeed = 1.0f;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.inventory.mainInventory[slot];
            if (stack == null) {
                continue;
            }
            float speed = stack.getStrVsBlock(block);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                bestSlot = slot;
            }
        }
        if (bestSlot >= 0 && player.inventory.currentItem != bestSlot) {
            player.inventory.currentItem = bestSlot;
        }
    }

    private void updatePanic(Minecraft mc) {
        if (ModuleManager.isEnabled("panic")) {
            ModuleManager.disableAll();
            mc.ingameGUI.getChatGUI().printChatMessage(
                    new ChatComponentText("[KKclient] Panic: every module is off"));
        }
    }

    private static int bestSwordSlot(EntityPlayer player) {
        int bestSlot = -1;
        float bestDamage = 0f;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.inventory.mainInventory[slot];
            if (stack == null || !(stack.getItem() instanceof ItemSword)) {
                continue;
            }
            float damage = 4.0f + ((ItemSword) stack.getItem()).getDamageVsEntity();
            if (damage > bestDamage) {
                bestDamage = damage;
                bestSlot = slot;
            }
        }
        return bestSlot;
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
     *
     * <p>Everything here is a real 1.8.9 setting: tiny render distance, all
     * particles off, no clouds, no bobbing, no fancy graphics, no shadows, no
     * VSync, a high frame cap and VBOs on. Render mixins remove the sky dome,
     * world border and particle layers, the weather strength is pinned to
     * zero, and entity/tile-entity draw calls are distance-culled by
     * {@link FpsBoost}. Together this removes the bulk of the per-frame work
     * on very weak CPUs/GPUs instead of only lowering a few sliders.</p>
     */
    private void updateFpsBoost(Minecraft mc) {
        boolean enabled = ModuleManager.isEnabled("fpsboost")
                && mc.theWorld != null && mc.renderGlobal != null;

        if (enabled && !this.fpsBoostApplied) {
            GameSettings gs = mc.gameSettings;
            this.savedParticles = gs.particleSetting;
            this.savedClouds = gs.clouds;
            this.savedAmbientOcclusion = gs.ambientOcclusion;
            this.savedRenderDistance = gs.renderDistanceChunks;
            this.savedFancyGraphics = gs.fancyGraphics;
            this.savedEntityShadows = gs.entityShadows;
            this.savedViewBobbing = gs.viewBobbing;
            this.savedAnaglyph = gs.anaglyph;
            this.savedVsync = gs.enableVsync;
            this.savedFramerate = gs.limitFramerate;
            this.savedUseVbo = gs.useVbo;
            this.savedSmoothCamera = gs.smoothCamera;

            gs.particleSetting = 2;
            gs.clouds = 0;
            gs.ambientOcclusion = 0;
            gs.fancyGraphics = false;
            gs.entityShadows = false;
            gs.viewBobbing = false;
            gs.anaglyph = false;
            gs.enableVsync = false;
            gs.limitFramerate = 260;
            gs.useVbo = true;
            gs.smoothCamera = false;
            gs.renderDistanceChunks = 2;

            this.fpsBoostApplied = true;
            try {
                mc.renderGlobal.loadRenderers();
            } catch (RuntimeException ignored) {
                // World may be changing; settings still apply to new chunks.
            }
            try {
                mc.effectRenderer.clearEffects(mc.theWorld);
            } catch (RuntimeException ignored) {
                // No effect renderer yet (world loading).
            }
        } else if (!enabled && this.fpsBoostApplied) {
            GameSettings gs = mc.gameSettings;
            gs.particleSetting = this.savedParticles;
            gs.clouds = this.savedClouds;
            gs.ambientOcclusion = this.savedAmbientOcclusion;
            gs.renderDistanceChunks = this.savedRenderDistance;
            gs.fancyGraphics = this.savedFancyGraphics;
            gs.entityShadows = this.savedEntityShadows;
            gs.viewBobbing = this.savedViewBobbing;
            gs.anaglyph = this.savedAnaglyph;
            gs.enableVsync = this.savedVsync;
            gs.limitFramerate = this.savedFramerate;
            gs.useVbo = this.savedUseVbo;
            gs.smoothCamera = this.savedSmoothCamera;
            this.fpsBoostApplied = false;
            try {
                mc.renderGlobal.loadRenderers();
            } catch (RuntimeException ignored) {
                // Ignore.
            }
        }

        if (enabled) {
            // Rain and thunder are composited every frame. Zeroing the client
            // strengths removes the overlay, sound and darkening without
            // changing the server's real weather or the saved world info.
            mc.theWorld.setRainStrength(0f);
            mc.theWorld.setThunderStrength(0f);

            // A few mods bypass EffectRenderer.addEffect. Sweep leftover
            // effects periodically so they cannot pile up again.
            if (mc.effectRenderer != null
                    && (mc.theWorld.getTotalWorldTime() & 63L) == 0L) {
                mc.effectRenderer.clearEffects(mc.theWorld);
            }
        }
    }
}
