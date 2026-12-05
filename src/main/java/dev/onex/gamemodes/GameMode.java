package dev.onex.gamemodes;

public enum GameMode {
    CART("cart", "Cart PvP"), SWORD("sword", "Sword PvP"), CRYSTAL("crystal", "Crystal PvP"), UHC("uhc", "UHC"),
    AXE("axe", "Axe PvP"), DIAMOND_POT("dpot", "Diamond Pot"), NETHERITE_POT("npot", "Netherite Pot"),
    MACE("mace", "Mace PvP"), SPEAR("spear", "Spear PvP"), MACE_ELYTRA("elytra", "Mace Elytra PvP");

    public final String id, title;
    GameMode(String id, String title) { this.id = id; this.title = title; }

    public static GameMode byId(String id, GameMode fallback) {
        for (GameMode m : values()) if (m.id.equals(id)) return m;
        return fallback;
    }
}
