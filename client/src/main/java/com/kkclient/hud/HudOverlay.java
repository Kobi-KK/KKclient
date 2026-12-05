package com.kkclient.hud;

import com.kkclient.ClientEvents;
import com.kkclient.KKClient;
import com.kkclient.gui.HudEditorScreen;
import com.kkclient.module.ModuleManager;
import com.kkclient.ui.Draw;
import com.kkclient.ui.TextRenderer;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * Draws every live HUD module.
 *
 * Each element has its own position and scale in {@link HudLayout}. The same
 * measurement code is used by {@link HudEditorScreen}, so dragging a box in
 * the editor moves exactly what is drawn here.
 */
public final class HudOverlay {

    private static final String[] HUD_IDS = {
            "watermark", "fps", "cps", "speed", "coordinates", "direction", "clock",
            "memory", "ping", "saturation", "pvpinfo", "serveraddress", "playtime",
            "daycounter", "keystrokes", "potioneffects", "armorstatus", "scoreboard",
            "combo", "reach", "itemcounter", "stopwatch", "waila", "targetinfo",
            "crosshair", "biome", "health", "hunger", "xplevel", "entitycount",
            "nethercoords", "activemodules", "sprintstate"
    };

    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm:ss");
    private static final int LINE = 10;

    private static int fps;
    private static int frames;
    private static long fpsWindowStart;
    private static long clockSecond = -1L;
    private static String clockText = "";
    private static long sessionStart;
    private static long stopwatchStart;
    private static float speed;
    private static double lastSpeedX;
    private static double lastSpeedZ;
    private static long lastSpeedSample;
    private static int tickCounter;

    /** A measured HUD element, used by rendering and by the drag editor. */
    public static final class HudBox {
        public final String id;
        public final int x;
        public final int y;
        public final int w;
        public final int h;

        HudBox(String id, int x, int y, int w, int h) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        public boolean contains(int mouseX, int mouseY) {
            return mouseX >= this.x && mouseX < this.x + this.w
                    && mouseY >= this.y && mouseY < this.y + this.h;
        }
    }

    private enum Align {
        LEFT, RIGHT, CENTER
    }

    @SubscribeEvent
    public void onRenderPre(RenderGameOverlayEvent.Pre event) {
        if (event.type == RenderGameOverlayEvent.ElementType.CROSSHAIRS
                && ModuleManager.isEnabled("crosshair")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            lastSpeedSample = 0L;
            stopwatchStart = 0L;
            return;
        }
        if (sessionStart == 0L) {
            sessionStart = System.currentTimeMillis();
        }
        if (ModuleManager.isEnabled("stopwatch")) {
            if (stopwatchStart == 0L) {
                stopwatchStart = System.currentTimeMillis();
            }
        } else {
            stopwatchStart = 0L;
        }

        tickCounter++;
        if (tickCounter % 5 == 0) {
            long now = System.currentTimeMillis();
            if (lastSpeedSample != 0L && now > lastSpeedSample) {
                double dx = mc.thePlayer.posX - lastSpeedX;
                double dz = mc.thePlayer.posZ - lastSpeedZ;
                double perSecond = Math.sqrt(dx * dx + dz * dz) * 1000.0D
                        / (double) (now - lastSpeedSample);
                speed = (float) (speed * 0.5D + perSecond * 0.5D);
            }
            lastSpeedX = mc.thePlayer.posX;
            lastSpeedZ = mc.thePlayer.posZ;
            lastSpeedSample = now;
        }
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        boolean editor = mc.currentScreen instanceof HudEditorScreen;
        if (mc.gameSettings.hideGUI || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (mc.currentScreen != null && !editor) {
            return;
        }
        if (sessionStart == 0L) {
            sessionStart = System.currentTimeMillis();
        }

        boolean depthWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean lightingWasOn = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blendWasOn = GL11.glIsEnabled(GL11.GL_BLEND);
        GlStateManager.disableDepth();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GlStateManager.disableLighting();
        GL11.glDisable(GL11.GL_LIGHTING);
        GlStateManager.enableBlend();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.setActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);
        GL11.glEnable(GL11.GL_TEXTURE_2D);

        updateFps();
        FontRenderer font = mc.fontRendererObj;
        ScaledResolution resolution = event.resolution;
        int width = resolution.getScaledWidth();
        int height = resolution.getScaledHeight();

        for (HudBox box : boxes(width, height, font)) {
            renderBox(mc, font, box);
        }

        if (!editor && ModuleManager.isEnabled("crosshair")) {
            drawCrosshair(width, height);
        }

        GlStateManager.bindTexture(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GlStateManager.color(1f, 1f, 1f, 1f);
        if (depthWasOn) {
            GlStateManager.enableDepth();
            GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
        if (lightingWasOn) {
            GlStateManager.enableLighting();
            GL11.glEnable(GL11.GL_LIGHTING);
        }
        if (!blendWasOn) {
            GlStateManager.disableBlend();
            GL11.glDisable(GL11.GL_BLEND);
        }
    }

    // ------------------------------------------------------------------ layout

    /**
     * Measures every enabled HUD element at its saved position. Used both for
     * drawing and for the editor's draggable outlines.
     */
    public static List<HudBox> boxes(int width, int height, FontRenderer font) {
        List<HudBox> result = new ArrayList<HudBox>();
        Minecraft mc = Minecraft.getMinecraft();
        for (String id : HUD_IDS) {
            if ("crosshair".equals(id) || !ModuleManager.isEnabled(id)) {
                continue;
            }
            int[] size = measure(mc, font, id);
            if (size[0] <= 0 || size[1] <= 0) {
                continue;
            }
            HudLayout.Pos pos = HudLayout.get(id);
            float scale = pos.scale;
            int w = Math.max(1, Math.round(size[0] * scale));
            int h = Math.max(1, Math.round(size[1] * scale));
            int x;
            Align align = align(id);
            if (align == Align.RIGHT) {
                x = Math.round(pos.x * width) - w;
            } else if (align == Align.CENTER) {
                x = Math.round(pos.x * width) - w / 2;
            } else {
                x = Math.round(pos.x * width);
            }
            int y = Math.round(pos.y * height);
            result.add(new HudBox(id, x, y, w, h));
        }
        return result;
    }

    private static int[] measure(Minecraft mc, FontRenderer font, String id) {
        if ("keystrokes".equals(id)) {
            return new int[]{51, 69};
        }
        List<String> lines = content(mc, id);
        if (lines.isEmpty()) {
            // Keep a small placeholder so the editor can still grab elements
            // that only have content in some situations (WAILA, target info,
            // an empty scoreboard). The normal HUD draws nothing for these.
            return new int[]{Math.max(48, font.getStringWidth(id) + 8), LINE};
        }
        int max = 0;
        for (String line : lines) {
            max = Math.max(max, font.getStringWidth(line));
        }
        return new int[]{max, lines.size() * LINE};
    }

    private static Align align(String id) {
        if ("potioneffects".equals(id) || "armorstatus".equals(id)
                || "scoreboard".equals(id) || "stopwatch".equals(id)
                || "itemcounter".equals(id) || "combo".equals(id)
                || "reach".equals(id) || "targetinfo".equals(id)) {
            return Align.RIGHT;
        }
        if ("waila".equals(id)) {
            return Align.CENTER;
        }
        return Align.LEFT;
    }

    // ------------------------------------------------------------------ render

    private static void renderBox(Minecraft mc, FontRenderer font, HudBox box) {
        if ("keystrokes".equals(box.id)) {
            drawKeystrokes(font, box);
            return;
        }
        List<String> lines = content(mc, box.id);
        if (lines.isEmpty()) {
            return;
        }
        HudLayout.Pos pos = HudLayout.get(box.id);
        float scale = pos.scale;
        if ("coordinates".equals(box.id) || "scoreboard".equals(box.id)
                || "waila".equals(box.id)) {
            Draw.roundedRect(box.x - 3, box.y - 3, box.w + 6, box.h + 4, 3f, 0x77000000);
        }
        int color = 0xFFF2F2F5;
        Align align = align(box.id);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            float lineWidth = font.getStringWidth(line) * scale;
            float x = box.x;
            if (align == Align.RIGHT) {
                x = box.x + box.w - lineWidth;
            } else if (align == Align.CENTER) {
                x = box.x + (box.w - lineWidth) / 2f;
            }
            Draw.scaledText(font, line, x, box.y + i * LINE * scale, color, scale);
        }
    }

    private static void drawCrosshair(int width, int height) {
        int cx = width / 2;
        int cy = height / 2;
        int gap = 2;
        int length = 5;
        for (int pass = 0; pass < 2; pass++) {
            int color = pass == 0 ? 0x99000000 : 0xFFFFFFFF;
            int ox = pass == 0 ? 1 : 0;
            int oy = pass == 0 ? 1 : 0;
            Draw.rect(cx + gap + ox, cy + oy, length, 1, color);
            Draw.rect(cx - gap - length + ox, cy + oy, length, 1, color);
            Draw.rect(cx + ox, cy + gap + oy, 1, length, color);
            Draw.rect(cx + ox, cy - gap - length + oy, 1, length, color);
        }
    }

    private static void drawKeystrokes(FontRenderer font, HudBox box) {
        float scale = HudLayout.get("keystrokes").scale;
        int key = Math.max(10, Math.round(15f * scale));
        int gap = Math.max(2, Math.round(3f * scale));
        int row = key + gap;
        int x = box.x;
        int y = box.y;
        int big = key * 3 + gap * 2;

        drawKey(font, x + row, y, key, key, "W",
                Keyboard.isKeyDown(Keyboard.KEY_W), scale);
        drawKey(font, x, y + row, key, key, "A",
                Keyboard.isKeyDown(Keyboard.KEY_A), scale);
        drawKey(font, x + row, y + row, key, key, "S",
                Keyboard.isKeyDown(Keyboard.KEY_S), scale);
        drawKey(font, x + 2 * row, y + row, key, key, "D",
                Keyboard.isKeyDown(Keyboard.KEY_D), scale);

        int mouseWidth = (big - gap) / 2;
        drawKey(font, x, y + 2 * row, mouseWidth, key, "LMB",
                Mouse.isButtonDown(0), scale * 0.85f);
        drawKey(font, x + mouseWidth + gap, y + 2 * row, mouseWidth, key, "RMB",
                Mouse.isButtonDown(1), scale * 0.85f);

        drawKey(font, x, y + 3 * row, big, key, "SPACE",
                Keyboard.isKeyDown(Keyboard.KEY_SPACE), scale);
    }

    private static void drawKey(FontRenderer font, int x, int y, int w, int h,
                                String label, boolean pressed, float textScale) {
        Draw.roundedRect(x, y, w, h, 3f, pressed ? 0xCCFFFFFF : 0x55000000);
        if (!pressed) {
            Draw.roundedRect(x, y, w, h, 3f, 0x18FFFFFF);
        }
        int color = pressed ? 0xFF101014 : 0xFFE8E8EC;
        float textWidth = font.getStringWidth(label) * textScale;
        Draw.scaledText(font, label, x + (w - textWidth) / 2f,
                y + (h - 8f * textScale) / 2f, color, textScale);
    }

    // ----------------------------------------------------------------- content

    private static List<String> content(Minecraft mc, String id) {
        List<String> lines = new ArrayList<String>();
        EntityPlayer player = mc.thePlayer;
        if ("watermark".equals(id)) {
            lines.add("KKCLIENT v" + KKClient.VERSION);
            return lines;
        }
        if ("fps".equals(id)) {
            lines.add("FPS: " + fps);
            return lines;
        }
        if ("cps".equals(id)) {
            lines.add("CPS: " + ClientEvents.clicksPerSecond() + " / "
                    + ClientEvents.rightClicksPerSecond());
            return lines;
        }
        if ("speed".equals(id)) {
            lines.add("Speed: " + round1(speed) + " b/s");
            return lines;
        }
        if ("clock".equals(id)) {
            lines.add("Time: " + clock());
            return lines;
        }
        if ("memory".equals(id)) {
            Runtime runtime = Runtime.getRuntime();
            long used = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
            long max = runtime.maxMemory() / (1024L * 1024L);
            lines.add("Mem: " + used + "/" + max + " MB");
            return lines;
        }
        if ("playtime".equals(id)) {
            long start = sessionStart == 0L ? System.currentTimeMillis() : sessionStart;
            lines.add("Playtime: " + duration(System.currentTimeMillis() - start));
            return lines;
        }
        if ("stopwatch".equals(id)) {
            long start = stopwatchStart == 0L ? System.currentTimeMillis() : stopwatchStart;
            long millis = System.currentTimeMillis() - start;
            lines.add("Stopwatch: " + clockDuration(millis));
            return lines;
        }

        if (player == null || mc.theWorld == null) {
            return lines;
        }

        if ("coordinates".equals(id)) {
            int x = MathHelper.floor_double(player.posX);
            int y = MathHelper.floor_double(player.posY);
            int z = MathHelper.floor_double(player.posZ);
            lines.add("XYZ: " + x + ", " + y + ", " + z);
            String biome = mc.theWorld.getBiomeGenForCoords(new BlockPos(x, 0, z)).biomeName;
            lines.add("Biome: " + biome);
            lines.add("Dim: " + mc.theWorld.provider.getDimensionName());
            return lines;
        }
        if ("direction".equals(id)) {
            lines.add("Facing: " + direction(player.rotationYaw));
            return lines;
        }
        if ("ping".equals(id)) {
            lines.add("Ping: " + ping(mc));
            return lines;
        }
        if ("saturation".equals(id)) {
            lines.add("Sat: " + round1(player.getFoodStats().getSaturationLevel()));
            return lines;
        }
        if ("pvpinfo".equals(id)) {
            lines.add("HP: " + round1(player.getHealth() + player.getAbsorptionAmount()));
            lines.add("Armor: " + player.getTotalArmorValue());
            return lines;
        }
        if ("serveraddress".equals(id)) {
            lines.add("Server: " + serverAddress(mc));
            return lines;
        }
        if ("daycounter".equals(id)) {
            // Use the raw world info time: the Time Changer mixin locks
            // World.getWorldTime() to noon and would always report day 1.
            lines.add("Day: " + (mc.theWorld.getWorldInfo().getWorldTime() / 24000L + 1L));
            return lines;
        }
        if ("potioneffects".equals(id)) {
            for (PotionEffect effect : player.getActivePotionEffects()) {
                Potion potion = Potion.potionTypes[effect.getPotionID()];
                if (potion == null) {
                    continue;
                }
                String name = potion.getName();
                if (effect.getAmplifier() > 0) {
                    name = name + " " + (effect.getAmplifier() + 1);
                }
                lines.add(name + " " + durationSeconds(effect.getDuration() / 20));
            }
            return lines;
        }
        if ("armorstatus".equals(id)) {
            ItemStack[] armor = player.inventory.armorInventory;
            for (int i = armor.length - 1; i >= 0; i--) {
                ItemStack stack = armor[i];
                if (stack == null) {
                    continue;
                }
                String text = strip(stack.getDisplayName());
                if (stack.isItemStackDamageable()) {
                    text = text + " " + (stack.getMaxDamage() - stack.getItemDamage());
                }
                lines.add(text);
            }
            return lines;
        }
        if ("scoreboard".equals(id)) {
            Scoreboard board = mc.theWorld.getScoreboard();
            ScoreObjective objective = board.getObjectiveInDisplaySlot(1);
            if (objective == null) {
                return lines;
            }
            lines.add(strip(objective.getDisplayName()));
            Collection<Score> scores = board.getSortedScores(objective);
            int count = 0;
            for (Score score : scores) {
                // Keep the panel readable on small windows: a full sidebar can
                // have 15 entries, which would run off the bottom of the screen.
                if (count++ >= 10) {
                    break;
                }
                lines.add(strip(score.getPlayerName()) + ": " + score.getScorePoints());
            }
            return lines;
        }
        if ("combo".equals(id)) {
            lines.add("Combo: " + ClientEvents.combo());
            return lines;
        }
        if ("reach".equals(id)) {
            lines.add("Reach: " + round1(ClientEvents.lastReach()));
            return lines;
        }
        if ("itemcounter".equals(id)) {
            ItemStack held = player.getHeldItem();
            if (held == null) {
                lines.add("Held: -");
            } else {
                lines.add("Held: " + strip(held.getDisplayName()) + " x" + held.stackSize);
            }
            return lines;
        }
        if ("waila".equals(id)) {
            MovingObjectPosition hit = mc.objectMouseOver;
            if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                BlockPos pos = hit.getBlockPos();
                Block block = mc.theWorld.getBlockState(pos).getBlock();
                lines.add("Looking at: " + block.getLocalizedName());
            }
            return lines;
        }
        if ("targetinfo".equals(id)) {
            Entity target = mc.pointedEntity;
            if (target == null && mc.objectMouseOver != null) {
                target = mc.objectMouseOver.entityHit;
            }
            if (target != null) {
                if (target instanceof EntityLivingBase) {
                    EntityLivingBase living = (EntityLivingBase) target;
                    lines.add(strip(living.getName()) + "  "
                            + round1(living.getHealth()) + " HP");
                } else {
                    lines.add(strip(target.getName()));
                }
            }
            return lines;
        }
        if ("biome".equals(id)) {
            lines.add("Biome: " + mc.theWorld.getBiomeGenForCoords(
                    new BlockPos(player.posX, player.posY, player.posZ)).biomeName);
            return lines;
        }
        if ("health".equals(id)) {
            lines.add("HP: " + round1(player.getHealth()) + " / " + round1(player.getMaxHealth()));
            if (player.getAbsorptionAmount() > 0f) {
                lines.add("Absorb: " + round1(player.getAbsorptionAmount()));
            }
            return lines;
        }
        if ("hunger".equals(id)) {
            lines.add("Food: " + player.getFoodStats().getFoodLevel() + " / 20");
            lines.add("Sat: " + round1(player.getFoodStats().getSaturationLevel()));
            return lines;
        }
        if ("xplevel".equals(id)) {
            lines.add("XP: " + player.experienceLevel
                    + " (" + Math.round(player.experience * 100f) + "%)");
            return lines;
        }
        if ("entitycount".equals(id)) {
            lines.add("Entities: " + mc.theWorld.loadedEntityList.size());
            lines.add("Players: " + mc.theWorld.playerEntities.size());
            return lines;
        }
        if ("nethercoords".equals(id)) {
            int x = MathHelper.floor_double(player.posX);
            int z = MathHelper.floor_double(player.posZ);
            if (mc.theWorld.provider.getDimensionId() == -1) {
                lines.add("Overworld: " + (x * 8) + ", " + (z * 8));
            } else {
                lines.add("Nether: " + (x / 8) + ", " + (z / 8));
            }
            return lines;
        }
        if ("activemodules".equals(id)) {
            int shown = 0;
            int total = 0;
            for (com.kkclient.module.Module module : ModuleManager.all()) {
                if (!module.isEnabled()) {
                    continue;
                }
                total++;
                if (shown >= 8) {
                    continue;
                }
                lines.add(module.getName());
                shown++;
            }
            if (total > shown) {
                lines.add("+" + (total - shown) + " more");
            }
            return lines;
        }
        if ("sprintstate".equals(id)) {
            if (player.isSprinting()) {
                lines.add("State: Sprinting");
            } else if (player.isSneaking()) {
                lines.add("State: Sneaking");
            } else if (mc.thePlayer != null && mc.thePlayer.movementInput != null
                    && (mc.thePlayer.movementInput.moveForward != 0f
                    || mc.thePlayer.movementInput.moveStrafe != 0f)) {
                lines.add("State: Walking");
            } else {
                lines.add("State: Idle");
            }
            return lines;
        }
        return lines;
    }

    private static void updateFps() {
        long now = System.currentTimeMillis();
        if (fpsWindowStart == 0L) {
            fpsWindowStart = now;
        }
        frames++;
        long elapsed = now - fpsWindowStart;
        if (elapsed >= 1000L) {
            fps = Math.round(frames * 1000f / elapsed);
            frames = 0;
            fpsWindowStart = now;
        }
    }

    private static String clock() {
        long second = System.currentTimeMillis() / 1000L;
        if (second != clockSecond) {
            clockSecond = second;
            clockText = TIME_FORMAT.format(new Date());
        }
        return clockText;
    }

    private static String ping(Minecraft mc) {
        if (mc.getCurrentServerData() == null) {
            return "--";
        }
        long ping = mc.getCurrentServerData().pingToServer;
        return ping <= 0 ? "..." : (ping + " ms");
    }

    private static String serverAddress(Minecraft mc) {
        return mc.getCurrentServerData() == null
                ? "Singleplayer" : mc.getCurrentServerData().serverIP;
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

    private static String clockDuration(long millis) {
        long total = millis / 1000L;
        long minutes = total / 60L;
        long seconds = total % 60L;
        long tenths = millis % 1000L / 100L;
        return minutes + ":" + (seconds < 10 ? "0" : "") + seconds + "." + tenths;
    }

    private static String durationSeconds(long seconds) {
        long minutes = seconds / 60L;
        long rest = seconds % 60L;
        return minutes + ":" + (rest < 10 ? "0" : "") + rest;
    }

    private static String round1(float value) {
        return Float.toString(Math.round(value * 10f) / 10f);
    }

    /** Minecraft yaw: 0 = south, 90 = west, 180 = north, -90 = east. */
    private static String direction(float yaw) {
        String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        String[] axis = {"+Z", "-X +Z", "-X", "-X -Z", "-Z", "+X -Z", "+X", "+X +Z"};
        float degrees = ((yaw % 360f) + 360f) % 360f;
        int index = Math.round(degrees / 45f) % 8;
        return names[index] + " (" + axis[index] + ")";
    }

    private static String strip(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7' && i + 1 < text.length()) {
                i++;
                continue;
            }
            builder.append(c);
        }
        return builder.toString();
    }
}
