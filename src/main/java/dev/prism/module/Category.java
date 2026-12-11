package dev.prism.module;

public enum Category {
    COMBAT("Combat Visuals"),
    RENDER("Render"),
    HUD("HUD"),
    COSMETIC("Cosmetic");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
