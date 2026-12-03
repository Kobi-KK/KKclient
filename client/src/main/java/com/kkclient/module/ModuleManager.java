package com.kkclient.module;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Registry of every module shown in the in-game KKclient mod menu.
 *
 * The list mirrors the modules players know from Lunar Client. Most entries
 * are UI toggles for now; the live ones are read by
 * {@link com.kkclient.hud.HudOverlay} and {@link com.kkclient.ClientEvents}.
 */
public final class ModuleManager {

    public static final String CAT_ALL = "All";
    public static final String CAT_HUD = "HUD";
    public static final String CAT_PVP = "PvP";
    public static final String CAT_PERFORMANCE = "Performance";
    public static final String CAT_UTILITY = "Utility";
    public static final String CAT_COSMETICS = "Cosmetics";

    public static final List<String> CATEGORIES;

    static {
        List<String> cats = new ArrayList<String>();
        cats.add(CAT_ALL);
        cats.add(CAT_HUD);
        cats.add(CAT_PVP);
        cats.add(CAT_PERFORMANCE);
        cats.add(CAT_UTILITY);
        cats.add(CAT_COSMETICS);
        CATEGORIES = Collections.unmodifiableList(cats);
    }

    private static final List<Module> MODULES = new ArrayList<Module>();
    private static final Map<String, Module> BY_ID = new LinkedHashMap<String, Module>();

    private static File configFile;
    private static boolean loaded;

    static {
        registerDefaults();
    }

    private ModuleManager() {
    }

    private static void add(String id, String name, String description, String category, boolean enabled) {
        Module module = new Module(id, name, description, category, enabled);
        MODULES.add(module);
        BY_ID.put(id, module);
    }

    private static void registerDefaults() {
        // ------------------------------------------------------------------ HUD
        add("fps", "FPS", "Frames per second counter.", CAT_HUD, true);
        add("cps", "CPS", "Clicks per second counter.", CAT_HUD, false);
        add("coordinates", "Coordinates", "Shows your X, Y and Z position.", CAT_HUD, true);
        add("direction", "Direction HUD", "Compass direction you are facing.", CAT_HUD, true);
        add("clock", "Clock", "Real-world time on screen.", CAT_HUD, false);
        add("memory", "Memory Usage", "Used and maximum JVM memory.", CAT_HUD, false);
        add("ping", "Ping", "Latency to the current server.", CAT_HUD, false);
        add("keystrokes", "Key Strokes", "WASD, mouse and space input display.", CAT_HUD, false);
        add("armorstatus", "Armor Status", "Durability of your equipped armor.", CAT_HUD, true);
        add("potioneffects", "Potion Effects", "Active potions and their timers.", CAT_HUD, true);
        add("saturation", "Saturation", "Saturation and hunger values.", CAT_HUD, true);
        add("scoreboard", "Scoreboard", "Clean scoreboard without background.", CAT_HUD, true);
        add("serveraddress", "Server Address", "Shows the server you are connected to.", CAT_HUD, false);
        add("playtime", "Playtime", "Time spent in the current session.", CAT_HUD, false);
        add("daycounter", "Day Counter", "Current in-game day number.", CAT_HUD, false);
        add("combo", "Combo Counter", "Consecutive hit counter.", CAT_HUD, false);
        add("reach", "Reach Display", "Distance of your last hit.", CAT_HUD, false);
        add("pvpinfo", "PvP Info", "Compact PvP statistics panel.", CAT_HUD, false);
        add("stopwatch", "Stopwatch", "Simple stopwatch for timing fights.", CAT_HUD, false);
        add("itemcounter", "Item Counter", "Counts selected items in your inventory.", CAT_HUD, false);
        add("itemtracker", "Item Tracker", "Tracks picked up items for the session.", CAT_HUD, false);
        add("bossbar", "Boss Bar", "Custom boss bar rendering.", CAT_HUD, true);
        add("titles", "Titles", "Custom title and subtitle display.", CAT_HUD, true);
        add("cooldowns", "Cooldowns", "Item and ability cooldown display.", CAT_HUD, true);
        add("crosshair", "Crosshair", "Custom crosshair styles.", CAT_HUD, false);
        add("waypoints", "Waypoints", "Waypoint markers and beacon beams.", CAT_HUD, true);
        add("screenshotuploader", "Screenshot Uploader", "Uploads screenshots and copies a link.", CAT_HUD, true);
        add("nametags", "NameTags", "Cleaner player name tags.", CAT_HUD, true);
        add("tabeditor", "Tab Editor", "Customise the tab player list.", CAT_HUD, true);
        add("teamview", "Team View", "Highlights teammates in the tab list.", CAT_HUD, true);
        add("chat", "Chat", "Chat tweaks: timestamps, opacity and filters.", CAT_HUD, true);
        add("tntcountdown", "TNT Countdown", "Shows the fuse time on primed TNT.", CAT_HUD, false);
        add("uhcoverlay", "UHC Overlay", "Health and healing overlay for UHC.", CAT_HUD, false);

        // ------------------------------------------------------------------ PvP
        add("togglesprint", "Toggle Sprint", "Keeps sprint on while moving forward.", CAT_PVP, false);
        add("togglesneak", "Toggle Sneak", "Toggle sneaking instead of holding the key.", CAT_PVP, false);
        add("hitbox", "Hitbox", "Custom hitbox rendering.", CAT_PVP, false);
        add("hitcolor", "Hit Color", "Colour entities red when they are hit.", CAT_PVP, false);
        add("hurtcam", "Hurt Cam", "Disables or changes the damage camera shake.", CAT_PVP, false);
        add("blockoutline", "Block Outline", "Custom block selection outline.", CAT_PVP, false);
        add("snaplook", "Snaplook", "Hold X to look behind you.", CAT_PVP, false);

        // ------------------------------------------------------------ Performance
        add("motionblur", "Motion Blur", "Smooth frame trails. Costs some GPU time.", CAT_PERFORMANCE, false);
        add("fullbright", "Full Bright", "Removes darkness without using night vision.", CAT_PERFORMANCE, false);
        add("fpsboost", "FPS Boost", "Low-end preset: 4 chunks, minimal particles, no clouds, shadows or fancy light.", CAT_PERFORMANCE, false);
        add("fogcustomizer", "Fog Customizer", "Removes distance fog for a clearer view.", CAT_PERFORMANCE, false);
        add("fovchanger", "FOV Changer", "Extra field of view options.", CAT_PERFORMANCE, false);
        add("particlechanger", "Particle Changer", "Removes new particles for a solid FPS boost.", CAT_PERFORMANCE, false);
        add("weatherchanger", "Weather Changer", "Client-side weather control.", CAT_PERFORMANCE, false);
        add("timechanger", "Time Changer", "Client-side time of day control.", CAT_PERFORMANCE, false);
        add("lighting", "Lighting", "Custom world lighting presets.", CAT_PERFORMANCE, false);
        add("chunkborders", "Chunk Borders", "Draws chunk boundaries.", CAT_PERFORMANCE, false);

        // ---------------------------------------------------------------- Utility
        add("freelook", "Freelook", "Look around without turning your character.", CAT_UTILITY, true);
        add("zoom", "Zoom", "Hold C to zoom in.", CAT_UTILITY, true);
        add("menublur", "Menu Blur", "Blurs the world behind menus.", CAT_UTILITY, true);
        add("packorganizer", "Pack Organizer", "Sort and search resource packs.", CAT_UTILITY, true);
        add("scrollabletooltips", "Scrollable Tooltips", "Scroll long item tooltips.", CAT_UTILITY, true);
        add("worldeditcui", "WorldEdit CUI", "WorldEdit selection visualiser.", CAT_UTILITY, false);
        add("replaymod", "Replay Mod", "Record and replay your games.", CAT_UTILITY, false);
        add("mumblelink", "Mumble Link", "Positional voice chat integration.", CAT_UTILITY, false);
        add("hypixelquickplay", "Hypixel Quickplay", "Join games from the play menu instantly.", CAT_UTILITY, false);
        add("autotexthotkey", "Auto Text Hot Key", "Send preset chat messages with a key.", CAT_UTILITY, false);
        add("nickhider", "Nick Hider", "Hide your name on stream.", CAT_UTILITY, false);
        add("packdisplay", "Pack Display", "Shows the current pack on the pause screen.", CAT_UTILITY, false);
        add("hypixelmods", "Hypixel Mods", "Hypixel-specific quality of life tweaks.", CAT_UTILITY, true);
        add("hypixelbedwars", "Hypixel Bedwars", "Bedwars stats, timers and alerts.", CAT_UTILITY, true);
        add("waila", "WAILA", "Shows what block you are looking at.", CAT_UTILITY, false);
        add("bettersounds", "Better Sounds", "Cleaner sound engine and volume control.", CAT_UTILITY, false);

        // -------------------------------------------------------------- Cosmetics
        add("1.7visuals", "1.7 Visuals", "Restores the classic 1.7 look.", CAT_COSMETICS, true);
        add("2ditems", "2D Items", "Flat item sprites in your hand.", CAT_COSMETICS, false);
        add("3dskins", "3D Skins", "Layered 3D skin rendering.", CAT_COSMETICS, false);
        add("glintcolorizer", "Glint Colorizer", "Change the enchantment glint colour.", CAT_COSMETICS, false);
        add("itemphysics", "Item Physics", "Dropped items fall and rotate physically.", CAT_COSMETICS, false);
        add("oldanimations", "Old Animations", "1.7 blocking and swing animations.", CAT_COSMETICS, false);
        add("shinypots", "Shiny Pots", "Coloured glint on potion bottles.", CAT_COSMETICS, false);
        add("colorsaturation", "Color Saturation", "Boost or mute world colours.", CAT_COSMETICS, false);
    }

    public static List<Module> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<Module> byCategory(String category) {
        if (category == null || CAT_ALL.equalsIgnoreCase(category)) {
            return all();
        }
        List<Module> result = new ArrayList<Module>();
        for (Module module : MODULES) {
            if (module.getCategory().equalsIgnoreCase(category)) {
                result.add(module);
            }
        }
        return result;
    }

    public static Module get(String id) {
        return BY_ID.get(id);
    }

    public static boolean isEnabled(String id) {
        Module module = BY_ID.get(id);
        return module != null && module.isEnabled();
    }

    public static void setEnabled(String id, boolean enabled) {
        Module module = BY_ID.get(id);
        if (module != null && module.isEnabled() != enabled) {
            module.setEnabled(enabled);
            save();
        }
    }

    public static void toggle(String id) {
        Module module = BY_ID.get(id);
        if (module != null) {
            setEnabled(id, !module.isEnabled());
        }
    }

    /** Loads saved toggles from config/kkclient-modules.properties. */
    public static void load(File configDir) {
        if (configDir == null) {
            return;
        }
        configFile = new File(configDir, "kkclient-modules.properties");
        Properties props = new Properties();
        if (configFile.isFile()) {
            try {
                Reader reader = new InputStreamReader(new FileInputStream(configFile), Charset.forName("UTF-8"));
                try {
                    props.load(reader);
                } finally {
                    reader.close();
                }
            } catch (Exception ignored) {
                // A broken file should never stop the game from starting.
            }
        }
        for (Module module : MODULES) {
            String value = props.getProperty(module.getId());
            if (value != null) {
                module.setEnabled(Boolean.parseBoolean(value.trim()));
            }
        }
        loaded = true;
    }

    /** Writes every toggle to config/kkclient-modules.properties. */
    public static void save() {
        if (configFile == null) {
            return;
        }
        try {
            File parent = configFile.getParentFile();
            if (parent != null && !parent.isDirectory()) {
                parent.mkdirs();
            }
            Properties props = new Properties();
            for (Module module : MODULES) {
                props.setProperty(module.getId(), Boolean.toString(module.isEnabled()));
            }
            Writer writer = new OutputStreamWriter(new FileOutputStream(configFile), Charset.forName("UTF-8"));
            try {
                props.store(writer, "KKclient module toggles (right shift in game)");
            } finally {
                writer.close();
            }
        } catch (Exception ignored) {
            // Never crash the game because a settings file could not be saved.
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }
}
