package dev.onex.hud;

/** One HUD row. icon is an optional item handle, bar is 0..1 or negative for none. */
public record Line(String text, Object icon, double bar) {
    public static Line of(String text) { return new Line(text, null, -1); }
    public static Line of(String label, Object value) { return of(label + ": " + value); }
    public static Line icon(String text, Object handle) { return new Line(text, handle, -1); }
    public static Line bar(String text, double v) { return new Line(text, null, Math.max(0, Math.min(1, v))); }
}
