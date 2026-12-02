package com.kkclient;

import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

/**
 * Reads the small settings file written by the launcher
 * ({@code config/kkclient.properties}).
 *
 * Keeping this deliberately simple means the launcher can change client
 * behaviour without shipping a full in-game config framework yet.
 */
public final class KKConfig {

    private static Boolean fancyMenu;

    private KKConfig() {
    }

    /** Whether the custom KKclient main menu should replace the vanilla one. */
    public static boolean fancyMenu() {
        Boolean cached = fancyMenu;
        if (cached == null) {
            cached = readBoolean("fancyMenu", true);
            fancyMenu = cached;
        }
        return cached;
    }

    /** Forces the next {@link #fancyMenu()} call to re-read the file. */
    public static void refresh() {
        fancyMenu = null;
    }

    private static boolean readBoolean(String key, boolean fallback) {
        try {
            File file = new File(Minecraft.getMinecraft().mcDataDir, "config/kkclient.properties");
            if (!file.isFile()) {
                return fallback;
            }
            Properties props = new Properties();
            try (InputStream in = new FileInputStream(file)) {
                props.load(in);
            }
            String value = props.getProperty(key);
            return value == null ? fallback : Boolean.parseBoolean(value.trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
