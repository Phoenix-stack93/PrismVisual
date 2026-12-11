package dev.prism.module;

public enum Category {
    VISUALS("Visuals", true),
    COMBAT("Combat", true),
    HUD("HUD", true),
    UTILITIES("Utilities", true),
    SETTINGS("Settings", false);

    public final String title;
    /** Показывать ли вкладку в верхней панели. */
    public final boolean tab;

    Category(String title, boolean tab) {
        this.title = title;
        this.tab = tab;
    }
}
