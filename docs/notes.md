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
to open the KKclient mod menu. It is a Lunar-style card grid with ALL / HUD / PvP /
PERF / UTIL / COSM tabs, a search box and a green/red ENABLED/DISABLED bar on
every card. Click a card to toggle that module. Toggles are saved to
`config/kkclient-modules.properties`.

The title screen is intentionally minimal: **PLAY**, **MULTIPLAYER**, **QUIT**,
a small mods-grid button in the bottom-left and a gear button in the bottom-right
that opens the video settings. The KKclient wordmark is text for now and will be
replaced by the supplied logo.

## Live modules

HUD: FPS, CPS, Coordinates, Direction HUD, Clock, Memory Usage, Ping, Key Strokes,
Armor Status, Potion Effects, Saturation, Server Address, Playtime, Day Counter,
Combo Counter, Reach Display, PvP Info, Item Counter.

PvP: Toggle Sprint, Snaplook (**hold X**).

Performance: FPS Boost, Full Bright, Fog Customizer, Particle Changer, Motion Blur.

Utility: Zoom (**hold C**).

**FPS Boost** is a one-click low-end preset: 4 chunk render distance, no new
particles, no clouds, no entity shadows and fast lighting. It restores your old
video settings when disabled.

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
