package dev.onex.combat;

import java.util.ArrayDeque;
import java.util.Deque;

/** Client-side session statistics for one game mode. A "hit" is an attack whose target lost health shortly after. */
public final class CombatStats {
    private static final long COMBO_TIMEOUT = 3000, HIT_WINDOW = 600;
    private final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    public int attacks, hits, combo, bestCombo, timesDamaged;
    public double damageTaken, damageDealt;
    private long lastHit, pendingUntil;
    private int pendingTarget = -1;
    private float pendingHealth;

    public void leftClick(long now) { left.addLast(now); }
    public void rightClick(long now) { right.addLast(now); }

    private static int cps(Deque<Long> q, long now) {
        while (!q.isEmpty() && now - q.peekFirst() >= 1000) q.removeFirst();
        return q.size();
    }
    public int leftCps(long now) { return cps(left, now); }
    public int rightCps(long now) { return cps(right, now); }

    public void attack(int target, float targetHealth, long now) {
        attacks++;
        pendingTarget = target;
        pendingHealth = targetHealth;
        pendingUntil = now + HIT_WINDOW;
    }

    public int pendingTarget() { return pendingTarget; }

    public void observeTarget(float health, long now) {
        if (pendingTarget < 0) return;
        if (now > pendingUntil) { pendingTarget = -1; return; }
        if (health < pendingHealth) {
            hits++;
            combo++;
            bestCombo = Math.max(bestCombo, combo);
            damageDealt += pendingHealth - health;
            lastHit = now;
            pendingTarget = -1;
        }
    }

    public void damaged(double amount) {
        timesDamaged++;
        damageTaken += amount;
        combo = 0;
    }

    public void tick(long now) {
        cps(left, now);
        cps(right, now);
        if (combo > 0 && now - lastHit > COMBO_TIMEOUT) combo = 0;
    }

    public int accuracy() { return attacks == 0 ? 0 : Math.round(100f * hits / attacks); }

    public void reset() {
        left.clear();
        right.clear();
        attacks = hits = combo = bestCombo = timesDamaged = 0;
        damageTaken = damageDealt = 0;
        pendingTarget = -1;
    }
}
