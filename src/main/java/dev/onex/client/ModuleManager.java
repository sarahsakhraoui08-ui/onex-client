package dev.onex.client;

import dev.onex.gamemodes.GameMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ModuleManager {
    private final Map<String, Module> modules = new LinkedHashMap<>();
    public GameMode activeMode = GameMode.SWORD;

    public Module register(Module m) {
        if (modules.putIfAbsent(m.key(), m) != null) throw new IllegalStateException("Duplicate module " + m.key());
        m.defaultX = 0.01;
        return m;
    }

    public Module get(String key) {
        Module m = modules.get(key);
        if (m == null) throw new IllegalArgumentException("Unknown module " + key);
        return m;
    }

    public List<Module> all() { return new ArrayList<>(modules.values()); }

    public List<Module> list(Category category, GameMode mode) {
        return modules.values().stream()
                .filter(m -> m.category == category && (category != Category.COMBAT || m.mode == mode)).toList();
    }

    public List<Module> search(String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        return modules.values().stream().filter(m -> (m.name + " " + m.description + " "
                + (m.mode == null ? "" : m.mode.title)).toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    /** Enabled and currently applicable: combat modules only run for the active game mode. */
    public boolean running(Module m, boolean singleplayer) {
        return m.enabled() && (m.mode == null || m.mode == activeMode) && (!m.singleplayerOnly || singleplayer);
    }
}
