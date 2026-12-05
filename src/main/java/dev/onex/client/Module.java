package dev.onex.client;

import dev.onex.gamemodes.GameMode;
import dev.onex.hud.Line;
import dev.onex.settings.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class Module {
    public static final int NO_KEY = -1;

    public final String id, name, description;
    public final Category category;
    /** Non-null for combat modules: each game mode owns its own instance. */
    public final GameMode mode;
    public final List<Setting> settings = new ArrayList<>();
    private final boolean enabledByDefault;
    private boolean enabled;
    public int key = NO_KEY;
    /** Produces HUD rows; null for modules without a HUD panel. */
    private Supplier<List<Line>> hud;
    private Runnable onEnable, onDisable;
    public boolean singleplayerOnly;
    /** Default HUD position as a fraction of the screen. */
    public double defaultX, defaultY;

    public Module(Category category, GameMode mode, String id, String name, String description, boolean enabledByDefault) {
        this.category = category;
        this.mode = mode;
        this.id = id;
        this.name = name;
        this.description = description;
        this.enabledByDefault = this.enabled = enabledByDefault;
    }

    public String key() { return mode == null ? id : mode.id + "." + id; }
    public boolean enabled() { return enabled; }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        Runnable hook = value ? onEnable : onDisable;
        if (hook != null) hook.run();
    }

    public void toggle() { setEnabled(!enabled); }

    public void reset() {
        setEnabled(enabledByDefault);
        key = NO_KEY;
        settings.forEach(Setting::reset);
    }

    public Module add(Setting... s) { settings.addAll(List.of(s)); return this; }
    public Module hud(Supplier<List<Line>> provider) { hud = provider; return this; }
    public Module lifecycle(Runnable enable, Runnable disable) { onEnable = enable; onDisable = disable; return this; }
    public Module privateOnly() { singleplayerOnly = true; return this; }
    public boolean hasHud() { return hud != null; }
    public List<Line> lines() { return hud == null ? List.of() : hud.get(); }

    public Setting setting(String settingId) {
        for (Setting s : settings) if (s.id.equals(settingId)) return s;
        throw new IllegalArgumentException(key() + " has no setting " + settingId);
    }
    public boolean flag(String id) { return ((Setting.Bool) setting(id)).value; }
    public double number(String id) { return ((Setting.Number) setting(id)).value; }
    public int color(String id) { return ((Setting.Color) setting(id)).argb(); }
    public String choice(String id) { return ((Setting.Mode) setting(id)).value(); }
}
