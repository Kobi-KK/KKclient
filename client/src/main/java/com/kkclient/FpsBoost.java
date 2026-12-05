package com.kkclient;

import com.kkclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;

/**
 * Distance culling used while the FPS Boost module is active.
 *
 * <p>Vanilla 1.8.9 happily renders every entity and tile entity inside the
 * whole loaded area, even when it is hidden in fog. Skipping those draw calls
 * is one of the cheapest large wins on low-end machines. Players and bosses
 * keep generous ranges so fights stay readable.</p>
 */
public final class FpsBoost {

    /** Other players are still useful at range for PvP awareness. */
    public static final double PLAYER_RANGE = 48.0;
    /** Bosses and their hitbox parts stay visible across the whole view. */
    public static final double BOSS_RANGE = 96.0;
    /** Mobs, arrows, frames, etc. */
    public static final double ENTITY_RANGE = 20.0;
    /** Dropped items are tiny, so they can go sooner. */
    public static final double ITEM_RANGE = 16.0;
    /** Chests, signs, banners, skulls, conduits, ... */
    public static final double TILE_ENTITY_RANGE = 20.0;

    private FpsBoost() {
    }

    public static boolean isActive() {
        return ModuleManager.isEnabled("fpsboost")
                && Minecraft.getMinecraft().theWorld != null;
    }

    /**
     * Called from RenderManager with camera-relative coordinates, so the
     * squared distance is just x*x + y*y + z*z.
     */
    public static boolean cullEntity(Entity entity, double x, double y, double z) {
        if (!isActive() || entity == null) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (entity == mc.thePlayer || entity == mc.getRenderViewEntity()) {
            return false;
        }

        double range;
        if (entity instanceof EntityDragon || entity instanceof EntityDragonPart
                || entity instanceof EntityWither) {
            range = BOSS_RANGE;
        } else if (entity instanceof EntityPlayer) {
            range = PLAYER_RANGE;
        } else if (entity instanceof EntityItem) {
            range = ITEM_RANGE;
        } else {
            range = ENTITY_RANGE;
        }
        return x * x + y * y + z * z > range * range;
    }

    /** Called from TileEntityRendererDispatcher before a tile entity renders. */
    public static boolean cullTileEntity(TileEntity tileEntity) {
        if (!isActive() || tileEntity == null) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (view == null) {
            return false;
        }
        BlockPos pos = tileEntity.getPos();
        if (pos == null) {
            return false;
        }
        double dx = (pos.getX() + 0.5D) - view.posX;
        double dy = (pos.getY() + 0.5D) - view.posY;
        double dz = (pos.getZ() + 0.5D) - view.posZ;
        return dx * dx + dy * dy + dz * dz > TILE_ENTITY_RANGE * TILE_ENTITY_RANGE;
    }
}
