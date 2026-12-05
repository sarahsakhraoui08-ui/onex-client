package dev.onex.hud;

import dev.onex.client.Module;
import dev.onex.gamemodes.GameMode;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Position, scale and visibility of every HUD panel, stored separately per game mode. */
public final class HudLayouts {
    public static final double MIN_SCALE = 0.5, MAX_SCALE = 2.5;

    public static final class Element {
        public double x, y, scale = 1;
        public boolean visible = true;
    }

    private final Map<GameMode, Map<String, Element>> layouts = new EnumMap<>(GameMode.class);

    public Map<String, Element> of(GameMode mode) { return layouts.computeIfAbsent(mode, k -> new HashMap<>()); }

    public Element get(GameMode mode, Module module) {
        return of(mode).computeIfAbsent(module.key(), k -> {
            Element e = new Element();
            e.x = module.defaultX;
            e.y = module.defaultY;
            return e;
        });
    }

    public void reset(GameMode mode) { of(mode).clear(); }
    public void clear() { layouts.clear(); }
}
