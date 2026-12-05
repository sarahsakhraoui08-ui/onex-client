package dev.onex.player;

import static dev.onex.combat.CombatModules.fmt;

import dev.onex.client.Category;
import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.combat.CombatModules;
import dev.onex.hud.Line;
import dev.onex.settings.Setting;
import dev.onex.utilities.GameState;
import dev.onex.utilities.ItemInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class PlayerModules {
    private static Module add(Onex o, String id, String name, String description, Supplier<List<Line>> hud) {
        return o.modules.register(new Module(Category.PLAYER, null, id, name, description, false)).hud(hud);
    }

    public static void register(Onex o) {
        GameState s = o.state;
        add(o, "inventory_hud", "Inventory HUD", "Your main inventory contents.", () -> {
            List<Line> out = new ArrayList<>();
            for (int i = 9; i < s.inventory.size(); i++) {
                ItemInfo item = s.inventory.get(i);
                if (!item.isEmpty()) out.add(Line.icon(item.count() + "x " + item.name(), item.handle()));
            }
            int max = (int) o.modules.get("inventory_hud").number("rows");
            if (out.size() > max) out = new ArrayList<>(out.subList(0, max));
            if (out.isEmpty()) out.add(Line.of("Inventory empty"));
            return out;
        }).add(new Setting.Number("rows", "Max Rows", 9, 1, 27, 1));
        add(o, "armor_hud", "Armor HUD", "Worn armor with durability.", () -> {
            List<Line> out = new ArrayList<>();
            for (ItemInfo i : s.armor) if (!i.isEmpty()) out.add(Line.icon(i.durabilityText(), i.handle()));
            if (out.isEmpty()) out.add(Line.of("No armor"));
            return out;
        });
        add(o, "potion_effects", "Potion Effects", "Active effects and remaining time.", () -> CombatModules.effectLines(s));
        add(o, "health_display", "Health Display", "Health and absorption.", () -> List.of(
                Line.bar("HP " + fmt(s.health) + " +" + fmt(s.absorption), s.health / s.maxHealth)));
        add(o, "hunger", "Hunger Display", "Food and saturation.", () -> List.of(
                Line.bar("Food " + s.food, s.food / 20.0), Line.of("Saturation", fmt(s.saturation))));
        add(o, "durability", "Item Durability", "Durability of both hands.", () -> List.of(
                Line.of("Main", s.mainHand.durabilityText()), Line.of("Off", s.offHand.durabilityText())));
        add(o, "active_item", "Active Item", "Held item, count and enchantments.", () -> {
            List<Line> out = new ArrayList<>();
            out.add(Line.icon(s.mainHand.name() + " x" + s.mainHand.count(), s.mainHand.handle()));
            s.mainHand.enchantments().forEach((k, v) -> out.add(Line.of(k.replace('_', ' ') + " " + v)));
            return out;
        });
        add(o, "totems", "Totem Counter", "Totems of Undying carried.", () -> List.of(
                Line.of("Totems", s.count("totem_of_undying"))));
    }
}
