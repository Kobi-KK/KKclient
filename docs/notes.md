# KKclient

A custom Minecraft 1.8.9 client (launcher + client mod).

## Layout

- `launcher/` — Python launcher (customtkinter). Downloads and launches the game.
- `client/` — Java client code. Built ONLY in GitHub Actions (never locally).
- `docs/` — notes.

## How it is built

Push to `main` (or open a pull request). GitHub Actions runs `client/build.gradle.kts`
with Gradle 8.8 on JDK 17 and compiles the mod with a Java 8 toolchain.
The resulting jar is uploaded as the `KKclient-jar` artifact.

## Why Forge?

A 1.8.9 client needs LaunchWrapper, runtime deobfuscation and a Mixin bootstrap.
Those are provided by Forge. Shipping a pure vanilla `net.minecraft.launchwrapper.Launch`
tweaker would require redistributing deobfuscated Minecraft code, which is not allowed.
So KKclient is a Forge mod jar that is loaded by the Forge profile the launcher installs.

## Local notes

Do not run Gradle or download Minecraft dev environments locally.
