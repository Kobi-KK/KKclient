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
 * Every entry in this list is wired to real code:
 *
 * <ul>
 *   <li>HUD modules are drawn by {@link com.kkclient.hud.HudOverlay}.</li>
 *   <li>PvP / performance modules are applied by
 *       {@link com.kkclient.ClientEvents} and the mixins.</li>
 *   <li>Cosmetic modules are applied by
 *       {@link com.kkclient.cosmetic.Cosmetics}.</li>
 * </ul>
 *
 * There are no placeholder toggles: if a feature needed another mod or a
 * server plugin it was removed from the list.
 */
public final class ModuleManager {

    public static final String CAT_ALL = "All";
    public static final String CAT_HUD = "HUD";
    public static final String CAT_PVP = "PvP";
    public static final String CAT_MOVEMENT = "Movement";
    public static final String CAT_RENDER = "Render";
    public static final String CAT_PERFORMANCE = "Performance";
    public static final String CAT_UTILITY = "Utility";
    public static final String CAT_COSMETICS = "Cosmetics";

    public static final List<String> CATEGORIES;

    static {
        List<String> cats = new ArrayList<String>();
        cats.add(CAT_ALL);
        cats.add(CAT_HUD);
        cats.add(CAT_PVP);
        cats.add(CAT_MOVEMENT);
        cats.add(CAT_RENDER);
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
        add("watermark", "Watermark", "Shows the KKclient name and version.", CAT_HUD, true);
        add("fps", "FPS", "Frames per second counter.", CAT_HUD, true);
        add("cps", "CPS", "Left and right clicks per second.", CAT_HUD, false);
        add("speed", "Speed", "Horizontal movement speed in blocks per second.", CAT_HUD, false);
        add("coordinates", "Coordinates", "X / Y / Z, biome and dimension panel.", CAT_HUD, true);
        add("direction", "Direction HUD", "Compass direction you are facing.", CAT_HUD, true);
        add("clock", "Clock", "Real-world time on screen.", CAT_HUD, false);
        add("memory", "Memory Usage", "Used and maximum JVM memory.", CAT_HUD, false);
        add("ping", "Ping", "Latency to the current server.", CAT_HUD, false);
        add("saturation", "Saturation", "Current food saturation level.", CAT_HUD, true);
        add("pvpinfo", "PvP Info", "Your health, absorption and armor points.", CAT_HUD, true);
        add("serveraddress", "Server Address", "Shows the server you are connected to.", CAT_HUD, false);
        add("playtime", "Playtime", "Time spent in the current session.", CAT_HUD, false);
        add("daycounter", "Day Counter", "Current in-game day number.", CAT_HUD, false);
        add("keystrokes", "Key Strokes", "WASD, mouse buttons and space display.", CAT_HUD, false);
        add("potioneffects", "Potion Effects", "Active potions and their timers.", CAT_HUD, true);
        add("armorstatus", "Armor Status", "Durability of your equipped armor.", CAT_HUD, true);
        add("scoreboard", "Scoreboard", "Clean scoreboard without the vanilla background.", CAT_HUD, true);
        add("combo", "Combo Counter", "Consecutive hit counter.", CAT_HUD, false);
        add("reach", "Reach Display", "Distance of your last hit.", CAT_HUD, false);
        add("itemcounter", "Item Counter", "Name and amount of your held item.", CAT_HUD, false);
        add("stopwatch", "Stopwatch", "Starts when enabled; useful for timing fights.", CAT_HUD, false);
        add("waila", "WAILA", "Shows what block you are looking at.", CAT_HUD, false);
        add("targetinfo", "Target Info", "Name and health of the entity you are looking at.", CAT_HUD, false);
        add("crosshair", "Crosshair", "Replaces the vanilla crosshair with a clean cross.", CAT_HUD, false);
        add("biome", "Biome", "Name of the biome you are standing in.", CAT_HUD, false);
        add("health", "Health", "Health, absorption and max health.", CAT_HUD, false);
        add("hunger", "Hunger", "Food level and saturation.", CAT_HUD, false);
        add("xplevel", "XP Level", "Experience level and progress bar.", CAT_HUD, false);
        add("entitycount", "Entity Count", "Loaded entities and players around you.", CAT_HUD, false);
        add("nethercoords", "Nether Coords", "Converts your coordinates between Overworld and Nether.", CAT_HUD, false);
        add("activemodules", "Active Modules", "Compact list of the modules you have enabled.", CAT_HUD, false);
        add("sprintstate", "Sprint State", "Shows whether you are sprinting, sneaking or walking.", CAT_HUD, false);

        // ------------------------------------------------------------------ PvP
        add("hurtcam", "Hurt Cam", "Removes the damage camera shake.", CAT_PVP, false);
        add("blockoutline", "Block Outline", "Hides the block selection outline.", CAT_PVP, false);
        add("snaplook", "Snaplook", "Hold X to look behind you.", CAT_PVP, false);
        add("autosword", "Auto Sword", "Swaps to the strongest sword in your hotbar when you attack.", CAT_PVP, false);
        add("keepsprint", "Keep Sprint", "Keeps your sprint after landing a hit.", CAT_PVP, false);

        // ------------------------------------------------------------- Movement
        add("togglesprint", "Toggle Sprint", "Keeps sprint on while moving forward.", CAT_MOVEMENT, false);
        add("togglesneak", "Toggle Sneak", "Press the sneak key once to keep sneaking.", CAT_MOVEMENT, false);
        add("safewalk", "Safe Walk", "Stops you before you walk off a block edge.", CAT_MOVEMENT, false);
        add("autowalk", "Auto Walk", "Holds forward for you automatically.", CAT_MOVEMENT, false);
        add("bunnyhop", "Bunny Hop", "Jumps automatically while you run.", CAT_MOVEMENT, false);
        add("parkour", "Parkour", "Jumps for you at block edges while running forward.", CAT_MOVEMENT, false);
        add("step", "Step", "Raises your step height to one full block.", CAT_MOVEMENT, false);
        add("instantstop", "Instant Stop", "Removes leftover sliding when you stop moving.", CAT_MOVEMENT, false);

        // --------------------------------------------------------------- Render
        add("esp", "Player ESP", "Boxes around other players, visible through walls.", CAT_RENDER, false);
        add("tracers", "Tracers", "Lines from your camera to other players.", CAT_RENDER, false);
        add("itemesp", "Item ESP", "Boxes around dropped items.", CAT_RENDER, false);
        add("tntesp", "TNT ESP", "Boxes around primed TNT.", CAT_RENDER, false);
        add("breadcrumbs", "Breadcrumbs", "Draws a trail of where you have walked.", CAT_RENDER, false);
        add("antiblind", "Anti Blind", "Removes blindness and nausea from your screen.", CAT_RENDER, false);

        // ------------------------------------------------------------ Performance
        add("fpsboost", "FPS Boost", "Extreme low-end preset: 2 chunks, no particles/sky/clouds/weather, entity + tile-entity culling, no shadows, VSync off, VBO on.", CAT_PERFORMANCE, false);
        add("motionblur", "Motion Blur", "Smooth frame trails. Costs some GPU time.", CAT_PERFORMANCE, false);
        add("fullbright", "Full Bright", "Removes darkness without using night vision.", CAT_PERFORMANCE, false);
        add("fogcustomizer", "Fog Customizer", "Removes distance fog for a clearer view.", CAT_PERFORMANCE, false);
        add("particlechanger", "Particle Changer", "Removes new particles for a solid FPS boost.", CAT_PERFORMANCE, false);
        add("timechanger", "Time Changer", "Locks the client-side time to noon.", CAT_PERFORMANCE, false);
        add("weatherchanger", "Weather Changer", "Clears rain and thunder on your client.", CAT_PERFORMANCE, false);
        add("fovchanger", "FOV Changer", "Widens your field of view by 25%.", CAT_PERFORMANCE, false);

        // ---------------------------------------------------------------- Utility
        add("zoom", "Zoom", "Hold C to zoom in.", CAT_UTILITY, true);
        add("copycoords", "Copy Coordinates", "Press K to copy your X Y Z to the clipboard.", CAT_UTILITY, false);
        add("autotool", "Auto Tool", "Swaps to the best tool for the block you are mining.", CAT_UTILITY, false);
        add("autorespawn", "Auto Respawn", "Respawns instantly when the death screen would appear.", CAT_UTILITY, false);
        add("panic", "Panic", "Turns every module off in one click.", CAT_UTILITY, false);

        // -------------------------------------------------------------- Cosmetics
        add("customskin", "Custom Skin", "Uses skin.png from the kkclient folder.", CAT_COSMETICS, true);
        add("customcape", "Custom Cape", "Uses cape.png from the kkclient folder.", CAT_COSMETICS, true);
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

    /** Turns every module off in one save (used by Panic). */
    public static void disableAll() {
        boolean changed = false;
        for (Module module : MODULES) {
            if (module.isEnabled()) {
                module.setEnabled(false);
                changed = true;
            }
        }
        if (changed) {
            save();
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
