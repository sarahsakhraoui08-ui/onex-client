package dev.onex.utilities;

public final class Projection {
    private Projection() {}

    /** Screen position of a world point, or null if it is behind the camera. fov is vertical, in degrees. */
    public static int[] toScreen(GameState s, double x, double y, double z, int width, int height) {
        double dx = x - s.camX, dy = y - s.camY, dz = z - s.camZ;
        double yaw = Math.toRadians(s.camYaw), pitch = Math.toRadians(s.camPitch);
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -Math.sin(yaw) * Math.sin(pitch), uy = Math.cos(pitch), uz = Math.cos(yaw) * Math.sin(pitch);
        double depth = dx * fx + dy * fy + dz * fz;
        if (depth < 0.1) return null;
        double right = dx * rx + dz * rz, up = dx * ux + dy * uy + dz * uz;
        double focal = (height / 2.0) / Math.tan(Math.toRadians(s.fov) / 2);
        return new int[]{(int) Math.round(width / 2.0 + right * focal / depth), (int) Math.round(height / 2.0 - up * focal / depth)};
    }
}
