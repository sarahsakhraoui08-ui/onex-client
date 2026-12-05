package dev.onex.combat;

import dev.onex.client.Category;
import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.gamemodes.GameMode;
import dev.onex.hud.Line;
import dev.onex.settings.Setting;
import dev.onex.utilities.GameState;
import dev.onex.utilities.ItemInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Informational combat HUDs. Nothing here aims, clicks, places or sends anything. */
public final class CombatModules {
    private final Onex onex;
    private final GameState s;
    private GameMode mode;

    private CombatModules(Onex onex) {
        this.onex = onex;
        this.s = onex.state;
    }

    private Module add(String id, String name, String description, Supplier<List<Line>> hud) {
        return onex.modules.register(new Module(Category.COMBAT, mode, id, name, description, false)).hud(hud);
    }

    public static void register(Onex onex) {
        CombatModules c = new CombatModules(onex);
        for (GameMode m : GameMode.values()) {
            c.mode = m;
            c.build(m);
        }
    }

    private void build(GameMode m) {
        statistics();
        switch (m) {
            case CART -> {
                add("cart_hud", "Cart HUD", "Carts, rails and ignition items you carry.", () -> List.of(
                        count("TNT minecarts", "tnt_minecart"), Line.of("Rails", s.count("rail") + s.count("powered_rail")),
                        count("Bows", "bow"), count("Flint and steel", "flint_and_steel")));
                inventory();
                onex.modules.register(new Module(Category.COMBAT, m, "cart_markers", "Cart Indicators",
                        "Marks minecarts that are in your line of sight.", false)).add(new Setting.Color("color", "Marker Color", 6));
            }
            case SWORD -> {
                cps();
                combo();
                add("hits", "Hit Counter", "Confirmed hits and accuracy.", () -> {
                    CombatStats c = onex.stats(m);
                    return List.of(Line.of("Hits", c.hits), Line.of("Attacks", c.attacks), Line.of("Accuracy", c.accuracy() + "%"));
                });
                target();
                durability("sword", "Sword Durability", "sword");
                training();
            }
            case CRYSTAL -> {
                add("crystal_training", "Placement Training", "Shows whether the looked-at block can take an End Crystal.", () -> {
                    boolean base = s.blockId.equals("obsidian") || s.blockId.equals("bedrock");
                    String text = !base ? "Look at obsidian or bedrock" : s.blockTopClear ? "Space above is clear" : "Space above is blocked";
                    return List.of(Line.of(text), Line.of("Block", s.block));
                });
                add("crystal_counts", "Crystal Counters", "Obsidian, End Crystal and Totem counts.", () -> List.of(
                        count("Obsidian", "obsidian"), count("End Crystals", "end_crystal"), count("Totems", "totem_of_undying")));
                armor();
                inventory();
                onex.modules.register(new Module(Category.COMBAT, m, "crystal_markers", "Crystal Indicators",
                        "Marks End Crystals that are in your line of sight.", false)).add(new Setting.Color("color", "Marker Color", 7));
            }
            case UHC -> {
                health();
                armor();
                add("gapples", "Golden Apples", "Golden and enchanted golden apples.", () -> List.of(
                        count("Golden apples", "golden_apple"), count("Enchanted", "enchanted_golden_apple")));
                add("arrows", "Arrow Counter", "All arrow types you carry.", () -> List.of(Line.of("Arrows",
                        s.count("arrow") + s.count("spectral_arrow") + s.count("tipped_arrow"))));
                add("bow", "Bow Information", "Bow durability, Power level and draw progress.", () -> {
                    ItemInfo bow = s.find("bow");
                    List<Line> out = new ArrayList<>();
                    out.add(Line.of("Bow", bow.isEmpty() ? "none" : bow.durabilityText()));
                    out.add(Line.of("Power", bow.enchantments().getOrDefault("power", 0)));
                    if (s.usingItem && s.mainHand.id().equals("bow")) out.add(Line.bar("Draw", s.useTicks / 20.0));
                    return out;
                });
                potions();
                add("survival", "Survival Statistics", "Hunger, saturation and damage taken.", () -> List.of(
                        Line.of("Food", s.food), Line.of("Saturation", fmt(s.saturation)),
                        Line.of("Damage taken", fmt(onex.stats(m).damageTaken)), Line.of("Times damaged", onex.stats(m).timesDamaged)));
            }
            case AXE -> {
                durability("axe", "Axe Durability", "axe");
                add("shield", "Shield Status", "Your shield and whether the target is blocking.", () -> {
                    ItemInfo shield = s.find("shield");
                    return List.of(Line.of("Shield", shield.isEmpty() ? "none" : shield.durabilityText()),
                            Line.of("You", s.blocking ? "blocking" : "not blocking"),
                            Line.of("Target", s.target == null ? "-" : s.target.blocking() ? "blocking" : "open"));
                });
                add("cooldowns", "Cooldowns", "Attack charge and held item cooldown.", () -> List.of(
                        Line.bar("Attack", s.attackCooldown), Line.bar("Item ready", 1 - s.itemCooldown)));
                target();
            }
            case DIAMOND_POT, NETHERITE_POT -> {
                add("potion_count", "Potion Counter", "Splash, drink and lingering potions by type.", this::potionCounts);
                potions();
                armor();
                health();
            }
            case MACE -> {
                durability("mace", "Mace Durability", "mace");
                fall();
                target();
                smash();
            }
            case SPEAR -> {
                add("spear", "Spear Information", "Spear type, Lunge level and cooldown.", () -> {
                    ItemInfo spear = s.find("spear");
                    int lunge = spear.enchantments().getOrDefault("lunge", 0);
                    return List.of(Line.icon(spear.isEmpty() ? "No spear" : spear.name(), spear.handle()),
                            Line.of("Lunge", lunge > 0 ? "level " + lunge : "not present"),
                            Line.bar("Attack", s.attackCooldown));
                });
                durability("weapon", "Weapon Durability", "spear");
                target();
            }
            case MACE_ELYTRA -> {
                durability("elytra", "Elytra Durability", "elytra");
                add("mace_info", "Mace Information", "Mace durability and key enchantments.", () -> {
                    ItemInfo mace = s.find("mace");
                    return List.of(Line.of("Mace", mace.isEmpty() ? "none" : mace.durabilityText()),
                            Line.of("Density", mace.enchantments().getOrDefault("density", 0)),
                            Line.of("Wind Burst", mace.enchantments().getOrDefault("wind_burst", 0)));
                });
                add("flight", "Flight HUD", "Flight state, airspeed, climb rate and pitch.", () -> List.of(
                        Line.of("State", s.gliding ? "gliding" : s.onGround ? "grounded" : "airborne"),
                        Line.of("Airspeed", fmt(Math.sqrt(s.velX * s.velX + s.velY * s.velY + s.velZ * s.velZ) * 20) + " m/s"),
                        Line.of("Climb", fmt(s.velY * 20) + " m/s"), Line.of("Pitch", fmt(-s.pitch)),
                        count("Rockets", "firework_rocket")));
                add("altitude", "Altitude", "Current Y level.", () -> List.of(Line.of("Altitude", fmt(s.y))));
                fall();
            }
        }
    }

    private void statistics() {
        GameMode m = mode;
        Module module = add("stats", "Combat Statistics", "Session statistics for this game mode.", () -> {
            CombatStats c = onex.stats(m);
            return List.of(Line.of(m.title), Line.of("Attacks / hits", c.attacks + " / " + c.hits),
                    Line.of("Best combo", c.bestCombo), Line.of("Damage dealt", fmt(c.damageDealt)),
                    Line.of("Damage taken", fmt(c.damageTaken)));
        });
        module.lifecycle(null, onex.stats(m)::reset);
    }

    private void cps() {
        GameMode m = mode;
        add("cps", "CPS Counter", "Left and right clicks per second.", () -> {
            Module self = onex.modules.get(m.id + ".cps");
            String text = "CPS: " + onex.stats(m).leftCps(onex.now);
            if (self.flag("right")) text += " | " + onex.stats(m).rightCps(onex.now);
            return List.of(Line.of(text));
        }).add(new Setting.Bool("right", "Show Right Clicks", true));
    }

    private void combo() {
        GameMode m = mode;
        add("combo", "Combo Counter", "Consecutive hits without taking damage.",
                () -> List.of(Line.of("Combo", onex.stats(m).combo)));
    }

    private void target() {
        add("target", "Target HUD", "Health and distance of the entity under your crosshair.", () -> {
            GameState.Entity t = s.target;
            if (t == null) return List.of(Line.of("Target", "none"));
            return List.of(Line.of(t.name()), Line.bar(fmt(t.health()) + " / " + fmt(t.maxHealth()) + " HP",
                    t.health() / t.maxHealth()), Line.of("Distance", fmt(t.distance()) + " m"));
        });
    }

    private void training() {
        add("training", "Training Indicator", "Shows when your attack is fully charged.", () -> List.of(
                Line.bar(s.attackCooldown >= 0.99f ? "Ready" : "Charging", s.attackCooldown)));
    }

    private void durability(String id, String name, String item) {
        add(id + "_durability", name, "Durability of your " + item + ".", () -> {
            ItemInfo i = s.find(item);
            if (i.isEmpty()) return List.of(Line.of("No " + item));
            return List.of(Line.icon(i.durabilityText(), i.handle()), Line.bar(i.durabilityPercent() + "%", i.durabilityPercent() / 100.0));
        });
    }

    private void armor() {
        add("armor", "Armor Durability", "Durability of each worn armor piece.", () -> {
            List<Line> out = new ArrayList<>();
            for (ItemInfo i : s.armor) if (!i.isEmpty()) out.add(Line.icon(i.durabilityText() + " (" + i.durabilityPercent() + "%)", i.handle()));
            if (out.isEmpty()) out.add(Line.of("No armor"));
            return out;
        });
    }

    private void health() {
        add("health", "Health HUD", "Health and absorption.", () -> List.of(
                Line.bar("HP " + fmt(s.health) + " / " + fmt(s.maxHealth), s.health / s.maxHealth),
                Line.of("Absorption", fmt(s.absorption))));
    }

    private void potions() {
        add("effects", "Potion Effects", "Active effects and remaining time.", () -> effectLines(s));
    }

    private void inventory() {
        add("inventory", "Inventory Status", "Free slots and totems.", () -> List.of(
                Line.of("Free slots", s.inventory.stream().filter(ItemInfo::isEmpty).count()),
                count("Totems", "totem_of_undying"), Line.of("Held", s.mainHand.name())));
    }

    private void fall() {
        add("fall", "Fall Distance", "Blocks fallen since leaving the ground.",
                () -> List.of(Line.of("Fall distance", fmt(s.fallDistance))));
    }

    private void smash() {
        add("smash", "Smash Indicator", "Shows when a mace hit would count as a smash attack.", () -> List.of(
                Line.of(!s.gliding && s.fallDistance > 1.5 ? "SMASH READY" : "Build fall height"),
                Line.bar("Attack", s.attackCooldown)));
    }

    private List<Line> potionCounts() {
        java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
        List<ItemInfo> all = new ArrayList<>(s.inventory);
        all.add(s.offHand);
        for (ItemInfo i : all) {
            if (i.id().equals("potion") || i.id().equals("splash_potion") || i.id().equals("lingering_potion")) {
                counts.merge(i.name(), i.count(), Integer::sum);
            }
        }
        if (counts.isEmpty()) return List.of(Line.of("No potions"));
        return counts.entrySet().stream().map(e -> Line.of(e.getKey(), e.getValue())).toList();
    }

    private Line count(String label, String item) { return Line.of(label, s.count(item)); }

    public static List<Line> effectLines(GameState s) {
        if (s.effects.isEmpty()) return List.of(Line.of("No effects"));
        return s.effects.stream().map(e -> {
            String time = e.ticks() < 0 ? "inf" : String.format("%d:%02d", e.ticks() / 1200, e.ticks() / 20 % 60);
            return Line.of(e.name() + (e.amplifier() > 0 ? " " + (e.amplifier() + 1) : "") + "  " + time);
        }).toList();
    }

    public static String fmt(double v) { return String.format(Locale.ROOT, "%.1f", v); }
}
