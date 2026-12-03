package com.kkclient;

/**
 * Diagnostics for the vanilla font-atlas hook. If the hook never runs, the
 * mixin did not apply and vanilla screens (chat, options, server list) can
 * still show atlas corruption. The value is written from MixinFontRenderer.
 */
public final class FontHook {

    public static volatile boolean applied;
    public static volatile boolean reported;

    private FontHook() {
    }
}
