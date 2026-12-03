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

## Live modules

HUD: FPS, CPS, Coordinates, Direction HUD, Clock, Memory Usage, Ping, Key Strokes,
Armor Status, Potion Effects, Saturation, Server Address, Playtime, Day Counter,
Combo Counter, Reach Display, PvP Info, Item Counter.

PvP: Toggle Sprint, Snaplook (**hold X**).

Performance: Full Bright, Fog Customizer, Particle Changer, Motion Blur.

Utility: Zoom (**hold C**).

## Performance

The launcher automatically installs a lightweight 1.8.9 performance pack
(FPS Reducer, FoamFix, Purescale) and can add more Modrinth mods from its
Mods catalog. Particle Changer and Fog Customizer are the in-client toggles
that help most on very low-end machines.

## Local notes

Do not run Gradle or download Minecraft dev environments locally.
