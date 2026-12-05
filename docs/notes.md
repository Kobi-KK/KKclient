# KKclient

A custom Minecraft 1.8.9 client (launcher + client mod).

## Layout

- `launcher/` - Python launcher (customtkinter). Downloads and launches the game.
- `client/` - Java client code. Built ONLY in GitHub Actions (never locally).
- `docs/` - notes.

## How it is built

Push to `main` (or open a pull request). GitHub Actions runs `client/build.gradle.kts`
with Gradle 8.8 on JDK 17 and compiles the mod with a Java 8 toolchain.
The resulting jar is uploaded as the `KKclient-jar` artifact.

## Why Forge?

A 1.8.9 client needs LaunchWrapper, runtime deobfuscation and a Mixin bootstrap.
Those are provided by Forge. Shipping a pure vanilla `net.minecraft.launchwrapper.Launch`
tweaker would require redistributing deobfuscated Minecraft code, which is not allowed.
So KKclient is a Forge mod jar that is loaded by the Forge profile the launcher installs.

## Mod menu

Press **Right Shift** in game (or click **MODS** on the title screen / pause menu)
to open the KKclient mod menu. A left sidebar switches between ALL / HUD / PVP /
MOVE / RENDER / PERF / UTIL / COSM, the header owns the live search box, and the
content area is a responsive card grid that re-flows as the window or GUI scale
changes.

Every card shows an original 8x8 pixel-art icon, the module name, a short
description, its category tag and an animated toggle switch. Icons are drawn
procedurally from character grids (`ModuleIcons`), so there are no third-party
assets and they stay sharp at any scale. Click anywhere on a card to toggle that
module. The footer shows the module count, the KKclient version and the **HUD**
and **SKIN** buttons. Toggles are saved to
`config/kkclient-modules.properties`.

The title screen is intentionally minimal: **PLAY**, **MULTIPLAYER**, **QUIT**,
a small mods-grid button in the bottom-left and a gear button in the bottom-right
that opens the video settings. The KKclient wordmark is text for now and will be
replaced by the supplied logo. A 3D preview of your skin stands on the left side;
it uses the real player model, so the hat, jacket and sleeve layers are visible.

## Live modules

Every module in the menu is connected to real code. There are no placeholder
toggles.

The v0.10.1 menu has **67 modules** in seven categories:

HUD (33): Watermark, FPS, CPS (left / right), Speed, Coordinates (X/Y/Z + biome +
dimension), Direction, Clock, Memory, Ping, Saturation, PvP Info, Server
Address, Playtime, Day Counter, Key Strokes (WASD, LMB/RMB, space), Potion
Effects, Armor Status, Scoreboard, Combo Counter, Reach Display, Item Counter,
Stopwatch, WAILA, Target Info, Crosshair, Biome, Health, Hunger, XP Level,
Entity Count, Nether Coords, Active Modules and Sprint State.

PvP (5): Hurt Cam, Block Outline, Snaplook (**hold X**), Auto Sword (switches to
the strongest sword in your hotbar when you attack) and Keep Sprint.

Movement (8): Toggle Sprint, Toggle Sneak, Safe Walk (stops at block edges),
Auto Walk, Bunny Hop, Parkour (jumps at block edges), Step (one-block step
height) and Instant Stop.

Render (6): Player ESP, Tracers, Item ESP, TNT ESP, Breadcrumbs and Anti Blind
(removes blindness and nausea).

Performance (8): FPS Boost, Motion Blur, Full Bright, Fog Customizer, Particle
Changer, Time Changer (locks the client-side time to noon on multiplayer
servers), Weather Changer (clears rain and thunder), FOV Changer (+25% field of
view).

Utility (5): Zoom (**hold C**), Copy Coordinates (**press K**), Auto Tool
(switches to the best tool for the block you mine), Auto Respawn and Panic
(turns every module off in one click).

Cosmetics (2): Custom Skin and Custom Cape.

The vanilla sidebar is hidden while the Scoreboard HUD is enabled; the client
draws its own clean scoreboard so it can be moved and scaled in the HUD editor.

## HUD editor

Open the mod menu and click **HUD** in the footer. Every enabled HUD element gets
a box:

- **Drag** a box to move it.
- **Scroll** over a box to change its scale (0.6x to 1.8x).
- **Right click** a box to reset that element.
- **Esc** or **DONE** saves and closes; **RESET** restores every default.

Positions are saved as fractions of the screen in
`config/kkclient-hud.properties`, so the layout survives window resizes and GUI
scale changes. Only enabled modules are shown in the editor.

## Skin and cape

Open the mod menu and click **SKIN** in the footer. The folder
`<game dir>/kkclient/` holds:

- `skin.png` - a 64x64 skin (old 64x32 skins are converted automatically).
- `cape.png` - a 64x32 cape.

Replace the files at any time; the client reloads them within a second. The
screen also has a username field and a **GET SKIN** button which downloads that
player's current Mojang skin (and cape, if the profile has one) and saves them
as the two files above. The title-screen preview and the in-game player update
immediately.

The custom skin and cape are client-side cosmetics: other players keep seeing
your normal Mojang skin. That is what the vanilla server allows without
changing your Mojang account.

**FPS Boost** is an extreme one-click low-end preset: 2 chunk render
distance, no particles, no sky/clouds/world border, no rain or thunder, no
entity shadows, no view bobbing, no smooth camera, VSync off, a 260 FPS cap,
VBOs on and fast lighting. It also distance-culls entities (players 48 blocks,
bosses 96, other entities 20, items 16) and tile entities (20), so the client
skips draw calls that vanilla still makes inside the fog. It restores every
changed video setting when disabled.

**Motion Blur** uses two real framebuffers and blends the previous accumulated
frame over the new one (the same ping-pong technique FrostClient uses for
1.8.9). It is applied before the HUD, so text stays sharp. It is off by default
because the two full-screen copies cost GPU time on weak hardware.

## Rendering notes

The whole KKclient UI draws its own text straight from the vanilla font atlas
(`textures/font/ascii.png`) with explicit raw-GL binding instead of going through
`FontRenderer`. This is deliberate: `FontRenderer` binds through
`GlStateManager`, whose texture cache can go out of sync with other mods or
resource packs. When that happens the glyph bind is skipped and text samples the
block/item atlas - the "random sprite fragments" HUD bug. Our renderer binds the
atlas itself on every string, so that failure mode cannot happen.

`MixinFontRenderer` applies the same raw binding to vanilla screens (chat,
options, server list). The client logs `Font atlas hook: active` (or
`NOT APPLIED`) about two seconds after joining a world; if it says NOT APPLIED,
the mixin did not load and the log should be reported.

Shapes use immediate-mode triangles with texture unit 0 cleared and both the raw
and cached texture state reset, so no shape can accidentally sample the atlas.

## Performance

The launcher automatically installs a lightweight 1.8.9 performance pack
(FPS Reducer, FoamFix, Purescale) and can add more Modrinth mods from its
Mods catalog. Particle Changer and Fog Customizer are the in-client toggles
that help most on very low-end machines.

## Local notes

Do not run Gradle or download Minecraft dev environments locally.
