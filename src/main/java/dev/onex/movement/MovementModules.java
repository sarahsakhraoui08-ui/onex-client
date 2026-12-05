package dev.onex.movement;

import static dev.onex.combat.CombatModules.fmt;

import dev.onex.client.Category;
import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.hud.Line;
import dev.onex.settings.Setting;
import dev.onex.utilities.GameState;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class MovementModules {
    private static Module add(Onex o, String id, String name, String description, Supplier<List<Line>> hud) {
        return o.modules.register(new Module(Category.MOVEMENT, null, id, name, description, false)).hud(hud);
    }

    public static void register(Onex o) {
        GameState s = o.state;
        add(o, "sprint", "Sprint Status", "Sprinting, sneaking or walking.", () -> List.of(
                Line.of(s.sprinting ? "Sprinting" : s.sneaking ? "Sneaking" : "Walking")));
        add(o, "speed", "Speed Display", "Horizontal speed.", () -> {
            boolean km = o.modules.get("speed").choice("unit").equals("km/h");
            return List.of(Line.of("Speed", fmt(s.horizontalSpeed() * (km ? 3.6 : 1)) + (km ? " km/h" : " m/s")));
        }).add(new Setting.Mode("unit", "Unit", "m/s", "km/h"));
        add(o, "direction", "Direction Display", "Facing direction and yaw.", () -> List.of(Line.of(s.direction()),
                Line.of("Yaw", fmt(((s.yaw % 360) + 540) % 360 - 180))));
        add(o, "move_coords", "Movement Coordinates", "Position while moving.", () -> List.of(
                Line.of("XYZ", fmt(s.x) + " " + fmt(s.y) + " " + fmt(s.z))));
        add(o, "jumps", "Jump Counter", "Jumps this session.", () -> List.of(Line.of("Jumps", o.movement.jumps)));
        add(o, "move_stats", "Movement Statistics", "Distance travelled and top speed.", () -> List.of(
                Line.of("Distance", fmt(o.movement.distance) + " m"), Line.of("Top speed", fmt(o.movement.maxSpeed) + " m/s")));
        add(o, "move_hud", "Custom Movement HUD", "One panel with the fields you choose.", () -> {
            Module m = o.modules.get("move_hud");
            List<Line> out = new ArrayList<>();
            if (m.flag("speed")) out.add(Line.of("Speed", fmt(s.horizontalSpeed())));
            if (m.flag("direction")) out.add(Line.of(s.direction()));
            if (m.flag("vertical")) out.add(Line.of("Vertical", fmt(s.velY * 20)));
            if (m.flag("ground")) out.add(Line.of(s.onGround ? "On ground" : "In air"));
            return out;
        }).add(new Setting.Bool("speed", "Speed", true), new Setting.Bool("direction", "Direction", true),
                new Setting.Bool("vertical", "Vertical Speed", false), new Setting.Bool("ground", "Ground State", true));
    }
}
