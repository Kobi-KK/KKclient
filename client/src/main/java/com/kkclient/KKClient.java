package com.kkclient;

import com.kkclient.cosmetic.Cosmetics;
import com.kkclient.hud.HudLayout;
import com.kkclient.hud.HudOverlay;
import com.kkclient.hud.MotionBlur;
import com.kkclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.Logger;

import java.io.File;

/**
 * KKclient entry point.
 *
 * This is loaded as a Forge mod. Forge provides LaunchWrapper, runtime
 * deobfuscation and the Mixin bootstrap, which is the only reliable way to
 * run a 1.8.9 client without shipping Mojang's code.
 */
@Mod(
        modid = KKClient.MODID,
        name = KKClient.NAME,
        version = KKClient.VERSION,
        clientSideOnly = true,
        acceptedMinecraftVersions = "[1.8.9]"
)
public class KKClient {

    public static final String MODID = "kkclient";
    public static final String NAME = "KKclient";
    public static final String VERSION = "0.10.1";

    private static Logger logger;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        ModuleManager.load(event.getModConfigurationDirectory());
        HudLayout.load(event.getModConfigurationDirectory());
        File gameDir = event.getModConfigurationDirectory().getParentFile();
        if (gameDir == null) {
            gameDir = Minecraft.getMinecraft().mcDataDir;
        }
        Cosmetics.init(gameDir);
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        MinecraftForge.EVENT_BUS.register(new VisualEvents());
        MinecraftForge.EVENT_BUS.register(new HudOverlay());
        MinecraftForge.EVENT_BUS.register(new MotionBlur());
        logger.info("KKclient {} loaded", VERSION);
        System.out.println("[KKclient] KKclient " + VERSION + " loaded");
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        logger.info("KKclient initialized ({} modules)", ModuleManager.all().size());
    }

    public static Logger getLogger() {
        return logger;
    }
}
