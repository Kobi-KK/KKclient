package com.kkclient;

import com.kkclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * World-space visual modules: ESP, tracers, item/TNT boxes and breadcrumbs.
 *
 * Everything is drawn in {@link RenderWorldLastEvent}, so it uses the normal
 * world camera transform and works for any entity without touching the entity
 * renderers. Lines are drawn with depth testing off (so ESP is visible through
 * walls) and every GL state change is restored afterwards.
 */
public final class VisualEvents {

    private static final int MAX_TRAIL = 220;

    private final Deque<double[]> trail = new ArrayDeque<double[]>();
    private Object lastWorld;
    private int trailTicks;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            trail.clear();
            lastWorld = null;
            return;
        }
        if (mc.theWorld != lastWorld) {
            trail.clear();
            lastWorld = mc.theWorld;
        }
        if (!ModuleManager.isEnabled("breadcrumbs")) {
            trail.clear();
            return;
        }
        if (++trailTicks % 3 != 0) {
            return;
        }
        trail.addLast(new double[]{
                mc.thePlayer.posX, mc.thePlayer.posY + 0.05, mc.thePlayer.posZ
        });
        while (trail.size() > MAX_TRAIL) {
            trail.removeFirst();
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            return;
        }
        boolean esp = ModuleManager.isEnabled("esp");
        boolean tracers = ModuleManager.isEnabled("tracers");
        boolean itemEsp = ModuleManager.isEnabled("itemesp");
        boolean tntEsp = ModuleManager.isEnabled("tntesp");
        boolean crumbs = ModuleManager.isEnabled("breadcrumbs") && !trail.isEmpty();
        if (!esp && !tracers && !itemEsp && !tntEsp && !crumbs) {
            return;
        }

        float partial = event.partialTicks;
        double viewerX = mc.getRenderManager().viewerPosX;
        double viewerY = mc.getRenderManager().viewerPosY;
        double viewerZ = mc.getRenderManager().viewerPosZ;

        boolean depthWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean lightingWasOn = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean textureWasOn = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean blendWasOn = GL11.glIsEnabled(GL11.GL_BLEND);

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glLineWidth(1.6f);
        try {
            if (esp || tracers) {
                for (Object object : mc.theWorld.playerEntities) {
                    EntityPlayer player = (EntityPlayer) object;
                    if (player == mc.thePlayer || player.isInvisible()) {
                        continue;
                    }
                    double x = interpolate(player.posX, player.lastTickPosX, partial) - viewerX;
                    double y = interpolate(player.posY, player.lastTickPosY, partial) - viewerY;
                    double z = interpolate(player.posZ, player.lastTickPosZ, partial) - viewerZ;
                    if (esp) {
                        drawBox(x, y, z, player.width, player.height, 0xFF55C7FF);
                    }
                    if (tracers) {
                        drawLine(0, 0, 0, x, y + player.height * 0.5, z, 0xFFFF6B6B);
                    }
                }
            }
            if (itemEsp || tntEsp) {
                for (Object object : mc.theWorld.loadedEntityList) {
                    Entity entity = (Entity) object;
                    boolean item = itemEsp && entity instanceof EntityItem;
                    boolean tnt = tntEsp && entity instanceof EntityTNTPrimed;
                    if (!item && !tnt) {
                        continue;
                    }
                    double x = interpolate(entity.posX, entity.lastTickPosX, partial) - viewerX;
                    double y = interpolate(entity.posY, entity.lastTickPosY, partial) - viewerY;
                    double z = interpolate(entity.posZ, entity.lastTickPosZ, partial) - viewerZ;
                    drawBox(x, y, z, entity.width + 0.1, entity.height + 0.1,
                            item ? 0xFFFFD166 : 0xFFFF5A3C);
                }
            }
            if (crumbs) {
                GL11.glBegin(GL11.GL_LINE_STRIP);
                GL11.glColor4f(0.42f, 0.85f, 0.55f, 0.85f);
                for (double[] point : trail) {
                    GL11.glVertex3d(point[0] - viewerX, point[1] - viewerY, point[2] - viewerZ);
                }
                GL11.glEnd();
            }
        } finally {
            GL11.glLineWidth(1f);
            if (depthWasOn) {
                GlStateManager.enableDepth();
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            } else {
                GlStateManager.disableDepth();
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            if (lightingWasOn) {
                GlStateManager.enableLighting();
                GL11.glEnable(GL11.GL_LIGHTING);
            } else {
                GlStateManager.disableLighting();
                GL11.glDisable(GL11.GL_LIGHTING);
            }
            if (textureWasOn) {
                GlStateManager.enableTexture2D();
                GL11.glEnable(GL11.GL_TEXTURE_2D);
            } else {
                GlStateManager.disableTexture2D();
                GL11.glDisable(GL11.GL_TEXTURE_2D);
            }
            if (blendWasOn) {
                GlStateManager.enableBlend();
                GL11.glEnable(GL11.GL_BLEND);
            } else {
                GlStateManager.disableBlend();
                GL11.glDisable(GL11.GL_BLEND);
            }
            GlStateManager.popMatrix();
        }
    }

    private static double interpolate(double now, double previous, float partial) {
        return previous + (now - previous) * partial;
    }

    private static void drawBox(double x, double y, double z,
                                double width, double height, int color) {
        double radius = width / 2.0 + 0.05;
        double top = y + height + 0.1;
        setColor(color);

        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex3d(x - radius, y, z - radius);
        GL11.glVertex3d(x + radius, y, z - radius);
        GL11.glVertex3d(x + radius, y, z + radius);
        GL11.glVertex3d(x - radius, y, z + radius);
        GL11.glEnd();

        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex3d(x - radius, top, z - radius);
        GL11.glVertex3d(x + radius, top, z - radius);
        GL11.glVertex3d(x + radius, top, z + radius);
        GL11.glVertex3d(x - radius, top, z + radius);
        GL11.glEnd();

        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3d(x - radius, y, z - radius);
        GL11.glVertex3d(x - radius, top, z - radius);
        GL11.glVertex3d(x + radius, y, z - radius);
        GL11.glVertex3d(x + radius, top, z - radius);
        GL11.glVertex3d(x + radius, y, z + radius);
        GL11.glVertex3d(x + radius, top, z + radius);
        GL11.glVertex3d(x - radius, y, z + radius);
        GL11.glVertex3d(x - radius, top, z + radius);
        GL11.glEnd();
    }

    private static void drawLine(double x1, double y1, double z1,
                                 double x2, double y2, double z2, int color) {
        setColor(color);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3d(x1, y1, z1);
        GL11.glVertex3d(x2, y2, z2);
        GL11.glEnd();
    }

    private static void setColor(int color) {
        GL11.glColor4f(((color >> 16) & 0xFF) / 255f,
                ((color >> 8) & 0xFF) / 255f,
                (color & 0xFF) / 255f,
                ((color >> 24) & 0xFF) / 255f);
    }
}
