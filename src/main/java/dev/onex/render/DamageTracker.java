package dev.onex.render;

import dev.onex.utilities.GameState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Floating numbers from observed health changes of visible entities. */
public final class DamageTracker {
    public record Mark(double x, double y, double z, float amount, long born) {}
    public static final long LIFETIME = 1200;
    private Map<Integer, Float> health = new HashMap<>();
    public final List<Mark> marks = new ArrayList<>();

    public void tick(GameState s, long now) {
        Map<Integer, Float> next = new HashMap<>();
        for (GameState.Entity e : s.entities) {
            if (!e.living()) continue;
            Float before = health.get(e.id());
            if (before != null && e.visible() && Math.abs(before - e.health()) >= 0.5f) {
                marks.add(new Mark(e.x(), e.y() + e.height(), e.z(), e.health() - before, now));
            }
            next.put(e.id(), e.health());
        }
        health = next;
        marks.removeIf(m -> now - m.born() > LIFETIME);
        while (marks.size() > 40) marks.remove(0);
    }

    public void clear() { health.clear(); marks.clear(); }
}
