package com.kkclient.hud;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Saves where every HUD element sits on screen.
 *
 * Positions are fractions of the scaled screen size, so the layout adapts when
 * the window or GUI scale changes. The HUD editor writes here while you drag,
 * and the values are stored in {@code config/kkclient-hud.properties}.
 */
public final class HudLayout {

    public static final class Pos {
        public float x;
        public float y;
        public float scale = 1f;
    }

    /** Minimum and maximum element scale used by the editor. */
    public static final float MIN_SCALE = 0.6f;
    public static final float MAX_SCALE = 1.8f;

    private static final Map<String, float[]> DEFAULTS = new LinkedHashMap<String, float[]>();
    private static final Map<String, Pos> POSITIONS = new HashMap<String, Pos>();

    private static File configFile;
    private static boolean loaded;

    static {
        // Left column. x/y are fractions of the scaled screen, so the HUD
        // moves with the window and GUI scale.
        def("watermark", 0.006f, 0.010f);
        def("fps", 0.006f, 0.054f);
        def("cps", 0.006f, 0.098f);
        def("speed", 0.006f, 0.142f);
        def("coordinates", 0.006f, 0.165f);
        def("direction", 0.006f, 0.300f);
        def("clock", 0.006f, 0.344f);
        def("memory", 0.006f, 0.388f);
        def("ping", 0.006f, 0.432f);
        def("saturation", 0.006f, 0.476f);
        def("pvpinfo", 0.006f, 0.520f);
        def("serveraddress", 0.006f, 0.612f);
        def("playtime", 0.006f, 0.654f);
        def("daycounter", 0.006f, 0.696f);
        def("keystrokes", 0.006f, 0.720f);
        // Second left column for the extra status HUDs.
        def("biome", 0.200f, 0.010f);
        def("health", 0.200f, 0.054f);
        def("hunger", 0.200f, 0.098f);
        def("xplevel", 0.200f, 0.142f);
        def("entitycount", 0.200f, 0.186f);
        def("nethercoords", 0.200f, 0.230f);
        def("sprintstate", 0.200f, 0.274f);
        def("activemodules", 0.200f, 0.500f);
        // Right column. The right edge is the anchor.
        def("potioneffects", 0.994f, 0.012f);
        def("armorstatus", 0.994f, 0.230f);
        def("scoreboard", 0.994f, 0.400f);
        def("stopwatch", 0.994f, 0.560f);
        def("itemcounter", 0.994f, 0.600f);
        def("combo", 0.994f, 0.640f);
        def("reach", 0.994f, 0.680f);
        def("targetinfo", 0.994f, 0.730f);
        // Centre / bottom, just above the hotbar.
        def("waila", 0.500f, 0.860f);
    }

    private HudLayout() {
    }

    private static void def(String id, float x, float y) {
        DEFAULTS.put(id, new float[]{x, y});
    }

    public static Pos get(String id) {
        Pos pos = POSITIONS.get(id);
        if (pos != null) {
            return pos;
        }
        float[] fallback = DEFAULTS.get(id);
        pos = new Pos();
        if (fallback != null) {
            pos.x = fallback[0];
            pos.y = fallback[1];
        }
        POSITIONS.put(id, pos);
        return pos;
    }

    public static void set(String id, float x, float y) {
        Pos pos = get(id);
        pos.x = clamp01(x);
        pos.y = clamp01(y);
    }

    public static void setScale(String id, float scale) {
        Pos pos = get(id);
        pos.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
    }

    public static void reset(String id) {
        POSITIONS.remove(id);
    }

    public static void resetAll() {
        POSITIONS.clear();
        save();
    }

    public static void load(File configDir) {
        if (configDir == null) {
            return;
        }
        configFile = new File(configDir, "kkclient-hud.properties");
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
                // A broken layout must never stop the game from starting.
            }
        }
        for (String id : DEFAULTS.keySet()) {
            Pos pos = get(id);
            pos.x = readFloat(props, id + ".x", pos.x);
            pos.y = readFloat(props, id + ".y", pos.y);
            pos.scale = readFloat(props, id + ".scale", pos.scale);
            pos.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, pos.scale));
        }
        loaded = true;
    }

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
            for (String id : DEFAULTS.keySet()) {
                Pos pos = get(id);
                props.setProperty(id + ".x", Float.toString(pos.x));
                props.setProperty(id + ".y", Float.toString(pos.y));
                props.setProperty(id + ".scale", Float.toString(pos.scale));
            }
            Writer writer = new OutputStreamWriter(new FileOutputStream(configFile), Charset.forName("UTF-8"));
            try {
                props.store(writer, "KKclient HUD layout (edit in game: mod menu > HUD)");
            } finally {
                writer.close();
            }
        } catch (Exception ignored) {
            // Never crash because a layout could not be written.
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }

    private static float readFloat(Properties props, String key, float fallback) {
        String value = props.getProperty(key);
        if (value == null) {
            return fallback;
        }
        try {
            float parsed = Float.parseFloat(value.trim());
            return Float.isNaN(parsed) || Float.isInfinite(parsed) ? fallback : parsed;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float clamp01(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, value));
    }
}
