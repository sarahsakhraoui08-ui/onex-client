package dev.onex.client;

public enum Category {
    COMBAT("Combat"), MOVEMENT("Movement"), PLAYER("Player"), RENDER("Render"), WORLD("World"),
    EXPLOITS("Exploits"), MISC("Misc"), SETTINGS("Settings"), HUD_EDITOR("HUD Editor");

    public final String title;
    Category(String title) { this.title = title; }
}
