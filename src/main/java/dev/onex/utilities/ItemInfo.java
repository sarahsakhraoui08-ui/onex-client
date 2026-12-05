package dev.onex.utilities;

import java.util.Map;

/** Plain description of an item stack. id is the path without namespace, e.g. "diamond_sword". */
public record ItemInfo(String id, String name, int count, int damage, int maxDamage,
                       Map<String, Integer> enchantments, Object handle) {
    public static final ItemInfo EMPTY = new ItemInfo("air", "Empty", 0, 0, 0, Map.of(), null);

    public boolean isEmpty() { return count <= 0 || id.equals("air"); }
    public int durability() { return maxDamage - damage; }
    public int durabilityPercent() { return maxDamage <= 0 ? 100 : Math.round(100f * durability() / maxDamage); }
    public String durabilityText() { return maxDamage <= 0 ? "-" : durability() + "/" + maxDamage; }
}
