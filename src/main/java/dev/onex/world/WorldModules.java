package dev.onex.world;

import static dev.onex.combat.CombatModules.fmt;

import dev.onex.client.Category;
import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.hud.Line;
import dev.onex.utilities.GameState;
import java.util.List;
import java.util.function.Supplier;

public final class WorldModules {
    private static void add(Onex o, String id, String name, String description, Supplier<List<Line>> hud) {
        o.modules.register(new Module(Category.WORLD, null, id, name, description, false)).hud(hud);
    }

    /** Minecraft day time 0 is 06:00. */
    public static String clock(long dayTime) {
        long t = Math.floorMod(dayTime + 6000, 24000L);
        return String.format("%02d:%02d", t / 1000, (t % 1000) * 60 / 1000);
    }

    public static void register(Onex o) {
        GameState s = o.state;
        add(o, "coordinates", "Coordinates", "Your position and the Nether equivalent.", () -> {
            boolean nether = s.dimension.endsWith("the_nether");
            double f = nether ? 8 : 0.125;
            return List.of(Line.of("XYZ", fmt(s.x) + " " + fmt(s.y) + " " + fmt(s.z)),
                    Line.of(nether ? "Overworld" : "Nether", fmt(s.x * f) + " " + fmt(s.z * f)));
        });
        add(o, "direction_hud", "Direction HUD", "Compass direction.", () -> List.of(Line.of(s.direction())));
        add(o, "biome", "Biome", "Current biome.", () -> List.of(Line.of("Biome", s.biome)));
        add(o, "time", "Time", "Day number and in-game clock.", () -> List.of(
                Line.of("Day " + (s.dayTime / 24000 + 1) + "  " + clock(s.dayTime))));
        add(o, "weather", "Weather", "Current weather.", () -> List.of(Line.of("Weather", s.weather)));
        add(o, "world_info", "World Information", "Dimension, difficulty, light and entities.", () -> List.of(
                Line.of("Dimension", s.dimension), Line.of("Difficulty", s.difficulty), Line.of("Light", s.light),
                Line.of("Entities nearby", s.entityCount)));
        add(o, "block_info", "Block Information", "The block under your crosshair.", () -> List.of(
                Line.of("Block", s.block), Line.of("Position", s.blockPos)));
        add(o, "performance", "FPS and Performance", "Frame rate and memory use.", () -> List.of(
                Line.of("FPS", s.fps), Line.of("Memory", s.memory)));
    }
}
