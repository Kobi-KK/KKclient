package com.kkclient.cosmetic;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kkclient.KKClient;
import com.kkclient.module.ModuleManager;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ImageBufferDownload;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.Map;
import java.util.UUID;

/**
 * Custom skin, custom cape and the title-screen skin preview.
 *
 * Files live in {@code <game dir>/kkclient/}:
 * <ul>
 *   <li>{@code skin.png} - a normal 64x64 (or old 64x32) skin.</li>
 *   <li>{@code cape.png} - a 64x32 cape.</li>
 * </ul>
 *
 * The files are watched for changes, so replacing them while the game is
 * running is enough. The SKIN screen can also download a player's current
 * Mojang skin + cape without leaving the game.
 */
public final class Cosmetics {

    private static final ResourceLocation LOCAL_SKIN =
            new ResourceLocation("kkclient", "skins/local_skin");
    private static final ResourceLocation LOCAL_CAPE =
            new ResourceLocation("kkclient", "skins/local_cape");

    private static final String README =
            "KKclient custom skin and cape\r\n"
            + "==============================\r\n\r\n"
            + "skin.png  - 64x64 skin (old 64x32 skins also work)\r\n"
            + "cape.png  - 64x32 cape\r\n\r\n"
            + "Replace these files while the game is running and KKclient reloads\r\n"
            + "them automatically. You can also download a player's current skin\r\n"
            + "from the SKIN screen inside the game.\r\n";

    private static File dataDir;
    private static ResourceLocation customSkin;
    private static ResourceLocation customCape;
    private static long skinStamp = -1L;
    private static long capeStamp = -1L;
    private static int tickCounter;
    private static boolean firstTick = true;

    private static volatile ResourceLocation profileSkin;
    private static boolean profileRequested;
    private static volatile String downloadStatus = "";

    private Cosmetics() {
    }

    public static void init(File mcDataDir) {
        if (mcDataDir == null) {
            return;
        }
        dataDir = new File(mcDataDir, "kkclient");
        try {
            if (!dataDir.isDirectory() && !dataDir.mkdirs()) {
                KKClient.getLogger().warn("Could not create {}", dataDir.getAbsolutePath());
            }
            File readme = new File(dataDir, "README.txt");
            if (!readme.isFile()) {
                FileOutputStream out = new FileOutputStream(readme);
                try {
                    out.write(README.getBytes(Charset.forName("UTF-8")));
                } finally {
                    out.close();
                }
            }
        } catch (Throwable ignored) {
            // A read-only game folder must never stop the client from loading.
        }
    }

    /** Called from the client tick; re-reads the files every second. */
    public static void tick() {
        if (dataDir == null) {
            return;
        }
        if (firstTick) {
            // Wait for the first client tick so the texture manager is ready.
            firstTick = false;
            reload(true);
            return;
        }
        if (++tickCounter % 20 != 0) {
            return;
        }
        reload(false);
    }

    public static synchronized void reload(boolean force) {
        if (dataDir == null) {
            return;
        }
        loadSkin(force);
        loadCape(force);
    }

    private static void loadSkin(boolean force) {
        File file = skinFile();
        Minecraft mc = Minecraft.getMinecraft();
        if (file == null || !file.isFile()) {
            if (customSkin != null) {
                try {
                    mc.getTextureManager().deleteTexture(LOCAL_SKIN);
                } catch (Throwable ignored) {
                    // Ignore.
                }
                customSkin = null;
                skinStamp = -1L;
            }
            return;
        }
        long stamp = file.lastModified();
        if (!force && customSkin != null && stamp == skinStamp) {
            return;
        }
        try {
            BufferedImage raw = ImageIO.read(file);
            if (raw == null) {
                return;
            }
            // ImageBufferDownload does the legacy 64x32 -> 64x64 conversion
            // and the vanilla alpha fixes. SkinManager does not expose
            // parseUserSkin itself; it is a method of IImageBuffer.
            BufferedImage parsed = new ImageBufferDownload().parseUserSkin(raw);
            if (parsed == null) {
                return;
            }
            // Delete the previous upload first; loadTexture only replaces the
            // map entry, so the old GL texture would otherwise leak on every
            // file change.
            mc.getTextureManager().deleteTexture(LOCAL_SKIN);
            mc.getTextureManager().loadTexture(LOCAL_SKIN, new DynamicTexture(parsed));
            customSkin = LOCAL_SKIN;
            skinStamp = stamp;
            KKClient.getLogger().info("KKclient custom skin loaded from {}", file.getAbsolutePath());
        } catch (Throwable error) {
            KKClient.getLogger().warn("KKclient could not load skin.png: {}", error.toString());
        }
    }

    private static void loadCape(boolean force) {
        File file = capeFile();
        Minecraft mc = Minecraft.getMinecraft();
        if (file == null || !file.isFile()) {
            if (customCape != null) {
                try {
                    mc.getTextureManager().deleteTexture(LOCAL_CAPE);
                } catch (Throwable ignored) {
                    // Ignore.
                }
                customCape = null;
                capeStamp = -1L;
            }
            return;
        }
        long stamp = file.lastModified();
        if (!force && customCape != null && stamp == capeStamp) {
            return;
        }
        try {
            BufferedImage image = ImageIO.read(file);
            if (image == null) {
                return;
            }
            mc.getTextureManager().deleteTexture(LOCAL_CAPE);
            mc.getTextureManager().loadTexture(LOCAL_CAPE, new DynamicTexture(image));
            customCape = LOCAL_CAPE;
            capeStamp = stamp;
            KKClient.getLogger().info("KKclient custom cape loaded from {}", file.getAbsolutePath());
        } catch (Throwable error) {
            KKClient.getLogger().warn("KKclient could not load cape.png: {}", error.toString());
        }
    }

    /** Custom skin for the local player, or {@code null} when vanilla should run. */
    public static ResourceLocation localSkin(EntityPlayer player) {
        if (customSkin == null || !ModuleManager.isEnabled("customskin")) {
            return null;
        }
        return Minecraft.getMinecraft().thePlayer == player ? customSkin : null;
    }

    /** Custom cape for the local player, or {@code null} when vanilla should run. */
    public static ResourceLocation localCape(EntityPlayer player) {
        if (customCape == null || !ModuleManager.isEnabled("customcape")) {
            return null;
        }
        return Minecraft.getMinecraft().thePlayer == player ? customCape : null;
    }

    /**
     * Skin used by the title-screen preview. Prefer the custom skin; otherwise
     * use the logged-in player's skin (downloaded once in the background) and
     * fall back to the default skin.
     */
    public static ResourceLocation previewSkin() {
        if (customSkin != null) {
            return customSkin;
        }
        requestProfileSkin();
        if (profileSkin != null) {
            return profileSkin;
        }
        Minecraft mc = Minecraft.getMinecraft();
        GameProfile profile = mc.getSession() == null ? null : mc.getSession().getProfile();
        UUID id = profile == null ? null : profile.getId();
        return DefaultPlayerSkin.getDefaultSkin(id == null ? new UUID(0L, 0L) : id);
    }

    private static void requestProfileSkin() {
        if (profileRequested) {
            return;
        }
        profileRequested = true;
        final Minecraft mc = Minecraft.getMinecraft();
        final GameProfile profile = mc.getSession() == null ? null : mc.getSession().getProfile();
        if (profile == null) {
            return;
        }
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> textures =
                            mc.getSkinManager().loadSkinFromCache(profile);
                    if (textures == null) {
                        return;
                    }
                    final MinecraftProfileTexture skin =
                            textures.get(MinecraftProfileTexture.Type.SKIN);
                    if (skin == null) {
                        return;
                    }
                    mc.addScheduledTask(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                profileSkin = mc.getSkinManager()
                                        .loadSkin(skin, MinecraftProfileTexture.Type.SKIN);
                            } catch (Throwable ignored) {
                                // Keep the default skin.
                            }
                        }
                    });
                } catch (Throwable ignored) {
                    // Offline mode and expired sessions land here.
                }
            }
        }, "KKclient-SkinPreview");
        thread.setDaemon(true);
        thread.start();
    }

    // ------------------------------------------------------------- downloading

    /** Downloads a player's skin and cape by username. Runs in the background. */
    public static void downloadProfile(final String username) {
        if (username == null || username.trim().isEmpty()) {
            downloadStatus = "Type a username first.";
            return;
        }
        final String name = username.trim();
        downloadStatus = "Downloading " + name + "...";
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JsonObject profile = parseJson(readUrl(
                            "https://api.mojang.com/users/profiles/minecraft/"
                                    + URLEncoder.encode(name, "UTF-8")));
                    if (profile == null || !profile.has("id")) {
                        downloadStatus = "Player not found: " + name;
                        return;
                    }
                    String id = profile.get("id").getAsString();
                    JsonObject session = parseJson(readUrl(
                            "https://sessionserver.mojang.com/session/minecraft/profile/" + id));
                    if (session == null || !session.has("properties")) {
                        downloadStatus = "No textures for " + name;
                        return;
                    }
                    JsonArray properties = session.getAsJsonArray("properties");
                    String value = null;
                    for (JsonElement element : properties) {
                        JsonObject property = element.getAsJsonObject();
                        if (property.has("name") && "textures".equals(
                                property.get("name").getAsString())) {
                            value = property.get("value").getAsString();
                            break;
                        }
                    }
                    if (value == null) {
                        downloadStatus = "No textures for " + name;
                        return;
                    }
                    String decoded = new String(java.util.Base64.getDecoder().decode(value),
                            Charset.forName("UTF-8"));
                    JsonObject root = parseJson(decoded);
                    JsonObject textures = root == null ? null : root.getAsJsonObject("textures");
                    if (textures == null) {
                        downloadStatus = "No textures for " + name;
                        return;
                    }
                    boolean gotSkin = false;
                    boolean gotCape = false;
                    if (textures.has("SKIN")) {
                        String url = textures.getAsJsonObject("SKIN").get("url").getAsString();
                        downloadFile(url, skinFile());
                        gotSkin = true;
                    }
                    if (textures.has("CAPE")) {
                        String url = textures.getAsJsonObject("CAPE").get("url").getAsString();
                        downloadFile(url, capeFile());
                        gotCape = true;
                    }
                    if (!gotSkin && !gotCape) {
                        downloadStatus = name + " has no skin or cape.";
                        return;
                    }
                    downloadStatus = "Saved " + (gotSkin ? "skin " : "")
                            + (gotCape ? "cape " : "") + "for " + name + ".";
                    Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                        @Override
                        public void run() {
                            reload(true);
                        }
                    });
                } catch (Throwable error) {
                    downloadStatus = "Download failed: " + error.getClass().getSimpleName();
                }
            }
        }, "KKclient-SkinDownload");
        thread.setDaemon(true);
        thread.start();
    }

    private static JsonObject parseJson(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return new JsonParser().parse(text).getAsJsonObject();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static String readUrl(String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setRequestProperty("User-Agent", "KKclient");
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }
            InputStream input = connection.getInputStream();
            try {
                Reader reader = new InputStreamReader(input, Charset.forName("UTF-8"));
                StringBuilder builder = new StringBuilder();
                char[] buffer = new char[2048];
                int read;
                while ((read = reader.read(buffer)) != -1) {
                    builder.append(buffer, 0, read);
                }
                return builder.toString();
            } finally {
                input.close();
            }
        } finally {
            connection.disconnect();
        }
    }

    private static void downloadFile(String address, File destination) throws Exception {
        if (destination == null) {
            return;
        }
        File parent = destination.getParentFile();
        if (parent != null && !parent.isDirectory()) {
            parent.mkdirs();
        }
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setRequestProperty("User-Agent", "KKclient");
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new java.io.IOException("HTTP " + connection.getResponseCode());
            }
            InputStream input = connection.getInputStream();
            try {
                OutputStream output = new FileOutputStream(destination);
                try {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        output.write(buffer, 0, read);
                    }
                } finally {
                    output.close();
                }
            } finally {
                input.close();
            }
        } finally {
            connection.disconnect();
        }
    }

    public static void openFolder() {
        if (dataDir == null) {
            return;
        }
        try {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(dataDir);
                return;
            }
        } catch (Throwable ignored) {
            // Fall through to explorer.
        }
        try {
            new ProcessBuilder("explorer.exe", dataDir.getAbsolutePath()).start();
        } catch (Throwable ignored) {
            downloadStatus = "Folder: " + dataDir.getAbsolutePath();
        }
    }

    public static String status() {
        return downloadStatus;
    }

    public static boolean hasCustomSkin() {
        return customSkin != null;
    }

    public static boolean hasCustomCape() {
        return customCape != null;
    }

    public static File folder() {
        return dataDir;
    }

    public static File skinFile() {
        return dataDir == null ? null : new File(dataDir, "skin.png");
    }

    public static File capeFile() {
        return dataDir == null ? null : new File(dataDir, "cape.png");
    }
}
