package com.kkclient.ui;

import com.kkclient.module.ModuleManager;

/**
 * Original 8x8 pixel-art icons for every KKclient module.
 *
 * Icons are plain strings of '#' and '.', drawn with {@link Draw#pixelArt}.
 * Nothing is loaded from disk, so there are no third-party icon assets and the
 * icons scale cleanly with GUI scale.
 */
public final class ModuleIcons {

    public static final int SWORD = 1;
    public static final int SHIELD = 2;
    public static final int CROSSHAIR = 3;
    public static final int HEART = 4;
    public static final int BOOT = 5;
    public static final int EYE = 6;
    public static final int SUN = 7;
    public static final int CLOCK = 8;
    public static final int BOLT = 9;
    public static final int CUBE = 10;
    public static final int PICKAXE = 11;
    public static final int CHEST = 12;
    public static final int POTION = 13;
    public static final int SIGNAL = 14;
    public static final int GEAR = 15;
    public static final int MONITOR = 16;
    public static final int BARS = 17;
    public static final int PLAY = 18;
    public static final int ARROW = 19;
    public static final int FLAME = 20;
    public static final int STAR = 21;
    public static final int MAP = 22;
    public static final int PIN = 23;
    public static final int FOOTPRINTS = 24;
    public static final int LIST = 25;
    public static final int WING = 26;
    public static final int CLOUD = 27;
    public static final int WIND = 28;
    public static final int SPARKLE = 29;
    public static final int SEARCH = 30;
    public static final int KEYBOARD = 31;
    public static final int HAND = 32;
    public static final int BELL = 33;
    public static final int CHAT = 34;
    public static final int SKIN = 35;
    public static final int GRID = 36;
    public static final int HOURGLASS = 37;
    public static final int COMPASS = 38;
    public static final int DROP = 39;
    public static final int TRASH = 40;

    private static final String[] SWORD_PIXELS = {
            "......#.",
            ".....##.",
            "....##..",
            "...##...",
            "..##....",
            ".##.....",
            "##......",
            "#......."
    };
    private static final String[] SHIELD_PIXELS = {
            "########",
            "#......#",
            "#.####.#",
            "#.####.#",
            "#.####.#",
            ".#....#.",
            "..#..#..",
            "...##..."
    };
    private static final String[] CROSSHAIR_PIXELS = {
            "#......#",
            "........",
            "...#....",
            "..###...",
            "..###...",
            "...#....",
            "........",
            "#......#"
    };
    private static final String[] HEART_PIXELS = {
            ".##..##.",
            "########",
            "########",
            "########",
            ".######.",
            "..####..",
            "...##...",
            "........"
    };
    private static final String[] BOOT_PIXELS = {
            "..##....",
            "..##....",
            "..##....",
            "..##....",
            "..####..",
            ".#####..",
            "#######.",
            "#######."
    };
    private static final String[] EYE_PIXELS = {
            "........",
            "..####..",
            ".#....#.",
            "#..##..#",
            "#..##..#",
            ".#....#.",
            "..####..",
            "........"
    };
    private static final String[] SUN_PIXELS = {
            "#..#..#.",
            "..#.#...",
            "...##...",
            "########",
            "...##...",
            "..#.#...",
            "#..#..#.",
            "........"
    };
    private static final String[] CLOCK_PIXELS = {
            "..####..",
            ".#....#.",
            "#..#...#",
            "#..#...#",
            "#..###.#",
            "#......#",
            ".#....#.",
            "..####.."
    };
    private static final String[] BOLT_PIXELS = {
            "....##..",
            "...##...",
            "..##....",
            ".#####..",
            "...##...",
            "..##....",
            ".##.....",
            "#......."
    };
    private static final String[] CUBE_PIXELS = {
            "..####..",
            ".#....#.",
            "#......#",
            "#......#",
            "#......#",
            "#......#",
            ".#....#.",
            "..####.."
    };
    private static final String[] PICKAXE_PIXELS = {
            ".######.",
            "#......#",
            "#..##..#",
            "...##...",
            "...##...",
            "...##...",
            "...##...",
            "...##..."
    };
    private static final String[] CHEST_PIXELS = {
            "........",
            ".######.",
            "#......#",
            "#..##..#",
            "#..##..#",
            "#......#",
            "########",
            "........"
    };
    private static final String[] POTION_PIXELS = {
            "...##...",
            "...##...",
            "..####..",
            ".#....#.",
            ".#....#.",
            "..#..#..",
            "..####..",
            "...##..."
    };
    private static final String[] SIGNAL_PIXELS = {
            "........",
            "......#.",
            "....#.#.",
            "..#.#.#.",
            "#.#.#.#.",
            "........",
            "........",
            "........"
    };
    private static final String[] GEAR_PIXELS = {
            "..####..",
            ".#.##.#.",
            "########",
            "##.##.##",
            "##.##.##",
            "########",
            ".#.##.#.",
            "..####.."
    };
    private static final String[] MONITOR_PIXELS = {
            "########",
            "#......#",
            "#......#",
            "#......#",
            "#......#",
            "########",
            "...##...",
            "..####.."
    };
    private static final String[] BARS_PIXELS = {
            "........",
            "......##",
            "......##",
            "...##.##",
            "...##.##",
            "##.##.##",
            "##.##.##",
            "##.##.##"
    };
    private static final String[] PLAY_PIXELS = {
            "...#....",
            "...##...",
            "...###..",
            "...####.",
            "...###..",
            "...##...",
            "...#....",
            "........"
    };
    private static final String[] ARROW_PIXELS = {
            "...#....",
            "..###...",
            ".#####..",
            "#######.",
            "...#....",
            "...#....",
            "...#....",
            "...#...."
    };
    private static final String[] FLAME_PIXELS = {
            "...##...",
            "..####..",
            ".######.",
            ".######.",
            "########",
            "########",
            ".######.",
            "..####.."
    };
    private static final String[] STAR_PIXELS = {
            "...#....",
            "...#....",
            "..###...",
            "#######.",
            ".#####..",
            "..###...",
            ".##.##..",
            "#.....#."
    };
    private static final String[] MAP_PIXELS = {
            "########",
            "#..#...#",
            "#..#...#",
            "#..#...#",
            "#..#...#",
            "#..#...#",
            "#..#...#",
            "########"
    };
    private static final String[] PIN_PIXELS = {
            "...##...",
            "..####..",
            ".######.",
            ".######.",
            "..####..",
            "...##...",
            "...##...",
            "........"
    };
    private static final String[] FOOTPRINTS_PIXELS = {
            ".##.....",
            ".##.....",
            "........",
            ".....##.",
            ".....##.",
            "........",
            "........",
            "........"
    };
    private static final String[] LIST_PIXELS = {
            "########",
            "........",
            "########",
            "........",
            "########",
            "........",
            "########",
            "........"
    };
    private static final String[] WING_PIXELS = {
            "..##....",
            ".####...",
            "######..",
            "#######.",
            ".######.",
            "..####..",
            "...##...",
            "........"
    };
    private static final String[] CLOUD_PIXELS = {
            "........",
            "..####..",
            ".######.",
            "########",
            "########",
            ".######.",
            "........",
            "........"
    };
    private static final String[] WIND_PIXELS = {
            "........",
            "..####..",
            "......#.",
            "..####..",
            "........",
            "..####..",
            "......#.",
            "..####.."
    };
    private static final String[] SPARKLE_PIXELS = {
            "...#....",
            "...#....",
            "..###...",
            "#######.",
            "..###...",
            "...#....",
            "...#....",
            "........"
    };
    private static final String[] SEARCH_PIXELS = {
            "..####..",
            ".#....#.",
            "#..##..#",
            "#..##..#",
            ".#....#.",
            "..####.#",
            ".......#",
            "........"
    };
    private static final String[] KEYBOARD_PIXELS = {
            "########",
            "#.#.#..#",
            "#.#.#..#",
            "#......#",
            "#.####.#",
            "#......#",
            "########",
            "........"
    };
    private static final String[] HAND_PIXELS = {
            "...#....",
            "..###...",
            ".#####..",
            ".#####..",
            ".#####..",
            "..###...",
            "...##...",
            "...##..."
    };
    private static final String[] BELL_PIXELS = {
            "...##...",
            "..####..",
            ".######.",
            ".######.",
            "########",
            "########",
            "...##...",
            "........"
    };
    private static final String[] CHAT_PIXELS = {
            ".######.",
            "#......#",
            "#.####.#",
            "#......#",
            ".######.",
            "..#.....",
            "...#....",
            "........"
    };
    private static final String[] SKIN_PIXELS = {
            "...##...",
            "..####..",
            "...##...",
            "..####..",
            ".######.",
            "..#..#..",
            "..#..#..",
            "..#..#.."
    };
    private static final String[] GRID_PIXELS = {
            "########",
            "#..#...#",
            "#..#...#",
            "########",
            "#..#...#",
            "#..#...#",
            "########",
            "........"
    };
    private static final String[] HOURGLASS_PIXELS = {
            "########",
            ".#....#.",
            "..#..#..",
            "...##...",
            "...##...",
            "..#..#..",
            ".#....#.",
            "########"
    };
    private static final String[] COMPASS_PIXELS = {
            "..####..",
            ".#....#.",
            "#..##..#",
            "#..##..#",
            "#..##..#",
            "#..##..#",
            ".#....#.",
            "..####.."
    };
    private static final String[] DROP_PIXELS = {
            "...##...",
            "..####..",
            ".######.",
            ".######.",
            "..####..",
            "...##...",
            "........",
            "........"
    };
    private static final String[] TRASH_PIXELS = {
            "..####..",
            "########",
            "#......#",
            "#.#..#.#",
            "#.#..#.#",
            "#.#..#.#",
            "#......#",
            "########"
    };

    private static final String[][] ICONS = {
            null,
            SWORD_PIXELS,
            SHIELD_PIXELS,
            CROSSHAIR_PIXELS,
            HEART_PIXELS,
            BOOT_PIXELS,
            EYE_PIXELS,
            SUN_PIXELS,
            CLOCK_PIXELS,
            BOLT_PIXELS,
            CUBE_PIXELS,
            PICKAXE_PIXELS,
            CHEST_PIXELS,
            POTION_PIXELS,
            SIGNAL_PIXELS,
            GEAR_PIXELS,
            MONITOR_PIXELS,
            BARS_PIXELS,
            PLAY_PIXELS,
            ARROW_PIXELS,
            FLAME_PIXELS,
            STAR_PIXELS,
            MAP_PIXELS,
            PIN_PIXELS,
            FOOTPRINTS_PIXELS,
            LIST_PIXELS,
            WING_PIXELS,
            CLOUD_PIXELS,
            WIND_PIXELS,
            SPARKLE_PIXELS,
            SEARCH_PIXELS,
            KEYBOARD_PIXELS,
            HAND_PIXELS,
            BELL_PIXELS,
            CHAT_PIXELS,
            SKIN_PIXELS,
            GRID_PIXELS,
            HOURGLASS_PIXELS,
            COMPASS_PIXELS,
            DROP_PIXELS,
            TRASH_PIXELS
    };

    private ModuleIcons() {
    }

    /** Draws an icon centered on (cx, cy), tinted by {@code color}. */
    public static void draw(int icon, float cx, float cy, float size, int color) {
        if (icon <= 0 || icon >= ICONS.length) {
            return;
        }
        Draw.pixelArt(ICONS[icon], cx - size / 2f, cy - size / 2f, size, color);
    }

    /** Picks an original icon for a module id, falling back to its category. */
    public static int forModule(String id, String category) {
        String key = id == null ? "" : id;
        switch (key) {
            case "watermark": return STAR;
            case "fps": return BARS;
            case "cps": return CROSSHAIR;
            case "speed": return BOOT;
            case "coordinates": return PIN;
            case "direction": return COMPASS;
            case "clock": return CLOCK;
            case "memory": return CUBE;
            case "ping": return SIGNAL;
            case "saturation": return HEART;
            case "pvpinfo": return HEART;
            case "serveraddress": return SIGNAL;
            case "playtime": return HOURGLASS;
            case "daycounter": return SUN;
            case "keystrokes": return KEYBOARD;
            case "potioneffects": return POTION;
            case "armorstatus": return SHIELD;
            case "scoreboard": return LIST;
            case "combo": return SWORD;
            case "reach": return CROSSHAIR;
            case "itemcounter": return CHEST;
            case "stopwatch": return CLOCK;
            case "waila": return EYE;
            case "targetinfo": return EYE;
            case "crosshair": return CROSSHAIR;
            case "biome": return MAP;
            case "health": return HEART;
            case "hunger": return HEART;
            case "xplevel": return STAR;
            case "entitycount": return EYE;
            case "nethercoords": return PIN;
            case "activemodules": return LIST;
            case "sprintstate": return BOOT;
            case "togglesprint": return BOOT;
            case "togglesneak": return BOOT;
            case "hurtcam": return EYE;
            case "blockoutline": return CUBE;
            case "snaplook": return EYE;
            case "autosword": return SWORD;
            case "keepsprint": return SWORD;
            case "safewalk": return SHIELD;
            case "autowalk": return FOOTPRINTS;
            case "bunnyhop": return ARROW;
            case "parkour": return ARROW;
            case "step": return BOOT;
            case "instantstop": return HAND;
            case "esp": return EYE;
            case "tracers": return ARROW;
            case "itemesp": return CHEST;
            case "tntesp": return FLAME;
            case "breadcrumbs": return FOOTPRINTS;
            case "antiblind": return EYE;
            case "fpsboost": return BOLT;
            case "motionblur": return WIND;
            case "fullbright": return SUN;
            case "fogcustomizer": return WIND;
            case "particlechanger": return SPARKLE;
            case "timechanger": return CLOCK;
            case "weatherchanger": return CLOUD;
            case "fovchanger": return EYE;
            case "zoom": return SEARCH;
            case "copycoords": return PIN;
            case "autotool": return PICKAXE;
            case "autorespawn": return HEART;
            case "panic": return BELL;
            case "customskin": return SKIN;
            case "customcape": return WING;
            default:
                break;
        }
        if (ModuleManager.CAT_HUD.equalsIgnoreCase(category)) {
            return MONITOR;
        }
        if (ModuleManager.CAT_PVP.equalsIgnoreCase(category)) {
            return SWORD;
        }
        if (ModuleManager.CAT_MOVEMENT.equalsIgnoreCase(category)) {
            return BOOT;
        }
        if (ModuleManager.CAT_RENDER.equalsIgnoreCase(category)) {
            return EYE;
        }
        if (ModuleManager.CAT_PERFORMANCE.equalsIgnoreCase(category)) {
            return BOLT;
        }
        if (ModuleManager.CAT_UTILITY.equalsIgnoreCase(category)) {
            return GEAR;
        }
        if (ModuleManager.CAT_COSMETICS.equalsIgnoreCase(category)) {
            return SKIN;
        }
        return GRID;
    }

    /** Icon used by the category sidebar. */
    public static int forCategory(String category) {
        if (ModuleManager.CAT_ALL.equalsIgnoreCase(category)) {
            return GRID;
        }
        if (ModuleManager.CAT_HUD.equalsIgnoreCase(category)) {
            return MONITOR;
        }
        if (ModuleManager.CAT_PVP.equalsIgnoreCase(category)) {
            return SWORD;
        }
        if (ModuleManager.CAT_MOVEMENT.equalsIgnoreCase(category)) {
            return BOOT;
        }
        if (ModuleManager.CAT_RENDER.equalsIgnoreCase(category)) {
            return EYE;
        }
        if (ModuleManager.CAT_PERFORMANCE.equalsIgnoreCase(category)) {
            return BOLT;
        }
        if (ModuleManager.CAT_UTILITY.equalsIgnoreCase(category)) {
            return GEAR;
        }
        if (ModuleManager.CAT_COSMETICS.equalsIgnoreCase(category)) {
            return SKIN;
        }
        return GRID;
    }
}
