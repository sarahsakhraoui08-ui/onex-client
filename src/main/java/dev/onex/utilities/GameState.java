package dev.onex.utilities;

import java.util.ArrayList;
import java.util.List;

/** Read-only snapshot of the game, refreshed by the adapter. */
public final class GameState {
    public record Effect(String name, int amplifier, int ticks) {}
    public record Entity(int id, String name, String type, double x, double y, double z, double height,
                         float health, float maxHealth, double distance, boolean visible, boolean blocking) {
        public boolean living() { return maxHealth > 0; }
        public boolean item() { return type.equals("item"); }
        public boolean player() { return type.equals("player"); }
    }

    public boolean inWorld, singleplayer, onGround, sprinting, sneaking, gliding, usingItem, blocking;
    public double x, y, z, velX, velY, velZ, fallDistance;
    public float yaw, pitch, health, maxHealth = 20, absorption, saturation, attackCooldown = 1, itemCooldown, fov = 70;
    public int food = 20, selectedSlot, useTicks, fps, ping, light;
    public double camX, camY, camZ;
    public float camYaw, camPitch;
    public double packetsIn, packetsOut;
    public long dayTime;
    public String biome = "-", weather = "Clear", dimension = "-", difficulty = "-", block = "-", blockId = "", blockPos = "-",
            serverBrand = "-", serverType = "-", gameVersion = "-", loaderVersion = "-", javaVersion = "-", memory = "-";
    public boolean blockTopClear;
    public int entityCount, modCount;
    public ItemInfo mainHand = ItemInfo.EMPTY, offHand = ItemInfo.EMPTY;
    /** Head, chest, legs, feet. */
    public final ItemInfo[] armor = {ItemInfo.EMPTY, ItemInfo.EMPTY, ItemInfo.EMPTY, ItemInfo.EMPTY};
    /** 36 slots: 0-8 hotbar. */
    public final List<ItemInfo> inventory = new ArrayList<>();
    public final List<Effect> effects = new ArrayList<>();
    public final List<Entity> entities = new ArrayList<>();
    public Entity target;

    public double horizontalSpeed() { return Math.hypot(velX, velZ) * 20; }

    public int count(String id) {
        int n = 0;
        for (ItemInfo i : inventory) if (i.id().equals(id)) n += i.count();
        if (offHand.id().equals(id)) n += offHand.count();
        return n;
    }

    /** First matching item: main hand, off hand, armor, then inventory. */
    public ItemInfo find(String suffix) {
        List<ItemInfo> all = new ArrayList<>(List.of(mainHand, offHand, armor[0], armor[1], armor[2], armor[3]));
        all.addAll(inventory);
        for (ItemInfo i : all) if (i.id().equals(suffix) || i.id().endsWith("_" + suffix)) return i;
        return ItemInfo.EMPTY;
    }

    public String direction() {
        String[] d = {"South (+Z)", "South West", "West (-X)", "North West", "North (-Z)", "North East", "East (+X)", "South East"};
        return d[Math.floorMod(Math.round(yaw / 45f), 8)];
    }
}
