package dev.onex.movement;

import dev.onex.utilities.GameState;

public final class MovementStats {
    public int jumps;
    public double distance, maxSpeed;
    private boolean started, wasOnGround;
    private double lastX, lastZ;

    public void tick(GameState s) {
        if (started) {
            double step = Math.hypot(s.x - lastX, s.z - lastZ);
            if (step < 10) distance += step; // larger steps are teleports or respawns
            if (wasOnGround && !s.onGround && s.velY > 0.2) jumps++;
            maxSpeed = Math.max(maxSpeed, s.horizontalSpeed());
        }
        started = true;
        wasOnGround = s.onGround;
        lastX = s.x;
        lastZ = s.z;
    }

    public void leaveWorld() { started = false; }

    public void reset() {
        jumps = 0;
        distance = maxSpeed = 0;
        started = false;
    }
}
