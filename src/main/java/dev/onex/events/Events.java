package dev.onex.events;

import dev.onex.utilities.GameState;

public final class Events {
    public record Tick(GameState state, long now) {}
    public record LeftClick(long now) {}
    public record RightClick(long now) {}
    public record Attack(int entityId, long now) {}
    private Events() {}
}
