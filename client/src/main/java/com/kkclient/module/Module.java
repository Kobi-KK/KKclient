package com.kkclient.module;

/**
 * A single toggleable KKclient module shown in the in-game mod menu.
 *
 * Most entries are UI previews for now; the ones implemented in
 * {@link com.kkclient.hud.HudOverlay} and {@link ModuleManager#tick} are live.
 */
public final class Module {

    private final String id;
    private final String name;
    private final String description;
    private final String category;
    private final boolean defaultEnabled;
    private boolean enabled;

    public Module(String id, String name, String description, String category, boolean defaultEnabled) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.defaultEnabled = defaultEnabled;
        this.enabled = defaultEnabled;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public boolean isDefaultEnabled() {
        return defaultEnabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
