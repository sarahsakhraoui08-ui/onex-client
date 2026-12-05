package dev.onex.render;

import static dev.onex.combat.CombatModules.fmt;

import dev.onex.client.Category;
import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.hud.Line;
import dev.onex.settings.Setting;
import dev.onex.utilities.GameState;
import java.util.List;

/** World overlays and game-side effects. Drawing lives in hud.HudRenderer, game effects in client.GameEffects. */
public final class RenderModules {
    private static Module add(Onex o, String id, String name, String description) {
        return o.modules.register(new Module(Category.RENDER, null, id, name, description, false));
    }

    public static void register(Onex o) {
        GameState s = o.state;
        add(o, "fullbright", "Fullbright", "Client-side night vision. Visual only.");
        add(o, "crosshair", "Custom Crosshair", "Replaces the vanilla crosshair.").add(
                new Setting.Mode("style", "Style", "Cross", "Dot", "Circle"),
                new Setting.Number("size", "Size", 4, 1, 12, 1), new Setting.Number("gap", "Gap", 2, 0, 8, 1),
                new Setting.Color("color", "Color", 1));
        add(o, "nametags", "Nametag Overlay", "Extra tag above players you can see.").add(
                new Setting.Bool("health", "Show Health", true), new Setting.Bool("distance", "Show Distance", true),
                new Setting.Color("color", "Color", 1));
        add(o, "item_esp", "Item ESP", "Labels dropped items. Singleplayer worlds only.").privateOnly().add(
                new Setting.Number("range", "Range", 32, 8, 64, 4), new Setting.Color("color", "Color", 5));
        add(o, "entity_info", "Entity Information", "Details of the targeted entity.").hud(() -> {
            GameState.Entity t = s.target;
            if (t == null) return List.of(Line.of("No entity targeted"));
            return List.of(Line.of(t.name()), Line.of("Type", t.type()), Line.of("Health", fmt(t.health())),
                    Line.of("Distance", fmt(t.distance())));
        });
        add(o, "particles", "Particle Customization", "Overrides the vanilla particle amount while enabled.").add(
                new Setting.Mode("amount", "Particles", "Minimal", "Decreased", "All"));
        add(o, "damage_indicators", "Damage Indicators", "Floating numbers when visible entities lose or gain health.").add(
                new Setting.Color("color", "Damage Color", 3), new Setting.Color("heal", "Healing Color", 4));
        add(o, "colors", "Custom HUD Colors", "Overrides the HUD text and border colors.").add(
                new Setting.Color("text", "Text Color", 1), new Setting.Color("border", "Border Color", 2));
    }
}
