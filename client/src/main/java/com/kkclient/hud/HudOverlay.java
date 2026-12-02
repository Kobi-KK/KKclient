package com.kkclient.hud;

import com.kkclient.ClientEvents;
import com.kkclient.module.ModuleManager;
import com.kkclient.ui.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Draws the live HUD modules (FPS, CPS, coordinates, direction, clock, memory,
 * ping and keystrokes) on top of the vanilla HUD.
 */
public final class HudOverlay {

    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm:ss");

    private int fps;
    private int frames;
    private long fpsWindowStart;
    private long clockSecond = -1L;
    private String clockText = "";

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.hideGUI || mc.currentScreen != null || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }

        updateFps();
        ScaledResolution resolution = event.resolution;
        int y = 4;
        FontRenderer font = mc.fontRendererObj;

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
        if (ModuleManager.isEnabled("keystrokes")) {
            drawKeystrokes(font, resolution);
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
        font.drawStringWithShadow(text, x, y, 0xFFFFFFFF);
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
        font.drawStringWithShadow(label, x + (width - textWidth) / 2, y + (height - 8) / 2, color);
    }
}
