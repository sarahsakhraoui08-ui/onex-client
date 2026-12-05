package dev.onex.client;

import dev.onex.combat.CombatModules;
import dev.onex.combat.CombatStats;
import dev.onex.events.EventBus;
import dev.onex.events.Events;
import dev.onex.exploits.ExploitModules;
import dev.onex.gamemodes.GameMode;
import dev.onex.hud.HudLayouts;
import dev.onex.misc.MiscModules;
import dev.onex.misc.Notifications;
import dev.onex.movement.MovementModules;
import dev.onex.movement.MovementStats;
import dev.onex.player.PlayerModules;
import dev.onex.render.DamageTracker;
import dev.onex.render.RenderModules;
import dev.onex.settings.GlobalSettings;
import dev.onex.utilities.GameState;
import dev.onex.world.WorldModules;
import java.util.EnumMap;
import java.util.Map;

/** Game-independent core: owns modules, settings, layouts and statistics. */
public final class Onex {
    public final ModuleManager modules = new ModuleManager();
    public final GlobalSettings global = new GlobalSettings();
    public final HudLayouts layouts = new HudLayouts();
    public final EventBus events = new EventBus();
    public final GameState state = new GameState();
    public final MovementStats movement = new MovementStats();
    public final DamageTracker damage = new DamageTracker();
    public final Notifications notifications = new Notifications();
    private final Map<GameMode, CombatStats> stats = new EnumMap<>(GameMode.class);
    private float lastHealth = -1;
    public long now;

    public Onex() {
        for (GameMode m : GameMode.values()) stats.put(m, new CombatStats());
        CombatModules.register(this);
        MovementModules.register(this);
        PlayerModules.register(this);
        RenderModules.register(this);
        WorldModules.register(this);
        ExploitModules.register(this);
        MiscModules.register(this);
        assignDefaultPositions();
        events.subscribe(Events.LeftClick.class, e -> stats().leftClick(e.now()));
        events.subscribe(Events.RightClick.class, e -> stats().rightClick(e.now()));
        events.subscribe(Events.Attack.class, this::onAttack);
        events.subscribe(Events.Tick.class, this::onTick);
    }

    public CombatStats stats() { return stats.get(modules.activeMode); }
    public CombatStats stats(GameMode mode) { return stats.get(mode); }

    /** Spreads HUD panels into columns so that defaults do not stack on top of each other. */
    private void assignDefaultPositions() {
        Map<String, Integer> used = new java.util.HashMap<>();
        for (Module m : modules.all()) {
            if (!m.hasHud()) continue;
            String group = m.mode == null ? "global" : m.mode.id;
            int n = used.merge(group, 1, Integer::sum) - 1;
            boolean combat = m.mode != null;
            m.defaultX = (combat ? 0.01 : 0.55) + (n / 6) * 0.22;
            m.defaultY = 0.02 + (n % 6) * 0.15;
        }
    }

    private void onAttack(Events.Attack e) {
        for (GameState.Entity entity : state.entities) {
            if (entity.id() == e.entityId() && entity.living()) {
                stats().attack(entity.id(), entity.health(), e.now());
                return;
            }
        }
    }

    private void onTick(Events.Tick t) {
        now = t.now();
        GameState s = t.state();
        if (!s.inWorld) {
            lastHealth = -1;
            movement.leaveWorld();
            damage.clear();
            return;
        }
        CombatStats c = stats();
        float total = s.health + s.absorption;
        if (lastHealth >= 0 && total < lastHealth - 0.01f) c.damaged(lastHealth - total);
        lastHealth = total;
        for (GameState.Entity e : s.entities) if (e.id() == c.pendingTarget()) c.observeTarget(e.health(), now);
        c.tick(now);
        movement.tick(s);
        damage.tick(s, now);
    }
}
