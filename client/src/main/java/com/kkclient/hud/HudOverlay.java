package com.kkclient.hud;

import com.kkclient.ClientEvents;
import com.kkclient.module.ModuleManager;
import com.kkclient.ui.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Draws every live HUD module (FPS, CPS, coordinates, direction, clock,
 * memory, ping, saturation, server, playtime, day, combo, reach, held item,
 * potions, armor and keystrokes).
 */
public final class HudOverlay {

    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm:ss");
    private static final ResourceLocation FONT_LOCATION =
            new ResourceLocation("textures/font/ascii.png");

    private int fps;
    private int frames;
    private long fpsWindowStart;
    private long clockSecond = -1L;
    private String clockText = "";
    private long sessionStart;

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.hideGUI || mc.currentScreen != null || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (this.sessionStart == 0L) {
            this.sessionStart = System.currentTimeMillis();
        }

        // Draw the HUD with a clean, predictable GL state. Raw GL is used next
        // to GlStateManager so a desynced cache cannot leave textures on.
        boolean depthWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean lightingWasOn = GL11.glIsEnabled(GL11.GL_LIGHTING);
        GlStateManager.disableDepth();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GlStateManager.disableLighting();
        GL11.glDisable(GL11.GL_LIGHTING);
        GlStateManager.enableBlend();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(1f, 1f, 1f, 1f);

        updateFps();
        ScaledResolution resolution = event.resolution;
        FontRenderer font = mc.fontRendererObj;
        int y = 4;

        if (ModuleManager.isEnabled("fps")) {
            drawLine(font, "FPS: " + this.fps, 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("cps")) {
            drawLine(font, "CPS: " + ClientEvents.clicksPerSecond(), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("coordinates")) {
            EntityPlayer player = mc.thePlayer;
            drawLine(font, "XYZ: " + MathHelper.floor_double(player.posX) + ", "
                    + MathHelper.floor_double(player.posY) + ", "
                    + MathHelper.floor_double(player.posZ), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("direction")) {
            drawLine(font, "Facing: " + direction(mc.thePlayer.rotationYaw), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("clock")) {
            drawLine(font, "Time: " + clock(), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("memory")) {
            Runtime runtime = Runtime.getRuntime();
            long used = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
            long max = runtime.maxMemory() / (1024L * 1024L);
            drawLine(font, "Memory: " + used + "/" + max + " MB", 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("ping")) {
            drawLine(font, "Ping: " + ping(mc), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("saturation")) {
            drawLine(font, "Saturation: " + round1(mc.thePlayer.getFoodStats().getSaturationLevel()), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("pvpinfo")) {
            drawLine(font, "HP: " + MathHelper.ceiling_float_int(mc.thePlayer.getHealth())
                    + " | Armor: " + mc.thePlayer.getTotalArmorValue(), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("serveraddress")) {
            drawLine(font, "Server: " + serverAddress(mc), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("playtime")) {
            drawLine(font, "Playtime: " + duration(System.currentTimeMillis() - this.sessionStart), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("daycounter")) {
            drawLine(font, "Day: " + (mc.theWorld.getWorldTime() / 24000L + 1L), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("combo")) {
            drawLine(font, "Combo: " + ClientEvents.combo(), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("reach")) {
            drawLine(font, "Reach: " + round1(ClientEvents.lastReach()), 4, y);
            y += 10;
        }
        if (ModuleManager.isEnabled("itemcounter")) {
            ItemStack held = mc.thePlayer.getHeldItem();
            if (held != null) {
                drawLine(font, "Item: " + held.getDisplayName() + " x" + held.stackSize, 4, y);
            }
            y += 10;
        }

        int rightY = 4;
        if (ModuleManager.isEnabled("potioneffects")) {
            rightY = drawPotionEffects(mc, font, resolution.getScaledWidth(), rightY);
        }
        if (ModuleManager.isEnabled("armorstatus")) {
            drawArmor(mc, font, resolution.getScaledWidth(), rightY);
        }
        if (ModuleManager.isEnabled("keystrokes")) {
            drawKeystrokes(font, resolution);
        }

        GlStateManager.bindTexture(0);
        GlStateManager.color(1f, 1f, 1f, 1f);
        if (depthWasOn) {
            GlStateManager.enableDepth();
            GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
        if (lightingWasOn) {
            GlStateManager.enableLighting();
            GL11.glEnable(GL11.GL_LIGHTING);
        }
    }

    private void updateFps() {
        long now = System.currentTimeMillis();
        if (this.fpsWindowStart == 0L) {
            this.fpsWindowStart = now;
        }
        this.frames++;
        long elapsed = now - this.fpsWindowStart;
        if (elapsed >= 1000L) {
            this.fps = Math.round(this.frames * 1000f / elapsed);
            this.frames = 0;
            this.fpsWindowStart = now;
        }
    }

    private static void drawLine(FontRenderer font, String text, int x, int y) {
        bindFont();
        font.drawStringWithShadow(text, x, y, 0xFFFFFFFF);
    }

    private static void drawRight(FontRenderer font, String text, int right, int y, int color) {
        bindFont();
        font.drawStringWithShadow(text, right - font.getStringWidth(text), y, color);
    }

    /**
     * Forces the font atlas. Without this a resource pack or OptiFine can leave
     * the block atlas bound while GlStateManager believes the font is active,
     * which makes every HUD string render as random item sprites.
     */
    private static void bindFont() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            ITextureObject texture = mc.getTextureManager().getTexture(FONT_LOCATION);
            if (texture != null && texture.getGlTextureId() > 0) {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture.getGlTextureId());
                GlStateManager.bindTexture(texture.getGlTextureId());
            }
        } catch (RuntimeException ignored) {
            // Font renderer will bind on its own if the lookup fails.
        }
    }

    private int drawPotionEffects(Minecraft mc, FontRenderer font, int width, int y) {
        for (PotionEffect effect : mc.thePlayer.getActivePotionEffects()) {
            Potion potion = Potion.potionTypes[effect.getPotionID()];
            if (potion == null) {
                continue;
            }
            int amplifier = effect.getAmplifier();
            String name = potion.getName();
            if (amplifier > 0) {
                name = name + " " + (amplifier + 1);
            }
            int seconds = effect.getDuration() / 20;
            String time = (seconds / 60) + ":" + (seconds % 60 < 10 ? "0" : "") + (seconds % 60);
            drawRight(font, name + " " + time, width - 4, y, 0xFFFFFFFF);
            y += 10;
        }
        return y;
    }

    private void drawArmor(Minecraft mc, FontRenderer font, int width, int y) {
        ItemStack[] armor = mc.thePlayer.inventory.armorInventory;
        for (int i = armor.length - 1; i >= 0; i--) {
            ItemStack stack = armor[i];
            if (stack == null) {
                continue;
            }
            String text = stack.getDisplayName();
            if (stack.isItemStackDamageable()) {
                text = text + " " + (stack.getMaxDamage() - stack.getItemDamage());
            }
            drawRight(font, text, width - 4, y, 0xFFFFFFFF);
            y += 10;
        }
    }

    private String clock() {
        long second = System.currentTimeMillis() / 1000L;
        if (second != this.clockSecond) {
            this.clockSecond = second;
            this.clockText = TIME_FORMAT.format(new Date());
        }
        return this.clockText;
    }

    private static String ping(Minecraft mc) {
        if (mc.getCurrentServerData() == null) {
            return "--";
        }
        long ping = mc.getCurrentServerData().pingToServer;
        return ping <= 0 ? "..." : (ping + " ms");
    }

    private static String serverAddress(Minecraft mc) {
        return mc.getCurrentServerData() == null ? "Singleplayer" : mc.getCurrentServerData().serverIP;
    }

    private static String duration(long millis) {
        long total = millis / 1000L;
        long hours = total / 3600L;
        long minutes = (total % 3600L) / 60L;
        long seconds = total % 60L;
        if (hours > 0L) {
            return hours + "h " + minutes + "m";
        }
        return minutes + "m " + (seconds < 10 ? "0" : "") + seconds + "s";
    }

    private static String round1(float value) {
        return Float.toString(Math.round(value * 10f) / 10f);
    }

    /** Minecraft yaw: 0 = south, 90 = west, 180 = north, -90 = east. */
    private static String direction(float yaw) {
        float wrapped = MathHelper.wrapAngleTo180_float(yaw);
        String compass;
        if (wrapped >= -45f && wrapped < 45f) {
            compass = "S";
        } else if (wrapped >= 45f && wrapped < 135f) {
            compass = "W";
        } else if (wrapped >= 135f || wrapped < -135f) {
            compass = "N";
        } else {
            compass = "E";
        }
        String axis;
        if (compass.equals("S")) {
            axis = "+Z";
        } else if (compass.equals("W")) {
            axis = "-X";
        } else if (compass.equals("N")) {
            axis = "-Z";
        } else {
            axis = "+X";
        }
        return compass + " (" + axis + ")";
    }

    private static void drawKeystrokes(FontRenderer font, ScaledResolution resolution) {
        int box = 16;
        int gap = 3;
        int x = 4;
        int bottom = resolution.getScaledHeight() - 6;
        int spaceY = bottom - box;
        int asdY = spaceY - gap - box;
        int wY = asdY - gap - box;

        drawKey(font, x + box + gap, wY, box, box, "W", Keyboard.isKeyDown(Keyboard.KEY_W));
        drawKey(font, x, asdY, box, box, "A", Keyboard.isKeyDown(Keyboard.KEY_A));
        drawKey(font, x + box + gap, asdY, box, box, "S", Keyboard.isKeyDown(Keyboard.KEY_S));
        drawKey(font, x + 2 * (box + gap), asdY, box, box, "D", Keyboard.isKeyDown(Keyboard.KEY_D));
        drawKey(font, x, spaceY, 3 * box + 2 * gap, box, "SPACE", Keyboard.isKeyDown(Keyboard.KEY_SPACE));
    }

    private static void drawKey(FontRenderer font, int x, int y, int width, int height,
                                String label, boolean pressed) {
        Draw.roundedRect(x, y, width, height, 3f, pressed ? 0xCCFFFFFF : 0x22FFFFFF);
        int color = pressed ? 0xFF101014 : 0xFFE8E8E8;
        int textWidth = font.getStringWidth(label);
        bindFont();
        font.drawStringWithShadow(label, x + (width - textWidth) / 2, y + (height - 8) / 2, color);
    }
}
