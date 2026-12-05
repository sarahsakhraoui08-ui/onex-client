package dev.onex.hud;

import static dev.onex.combat.CombatModules.fmt;

import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.render.DamageTracker;
import dev.onex.utilities.Canvas;
import dev.onex.utilities.GameState;
import dev.onex.utilities.Projection;
import dev.onex.utilities.Theme;
import java.util.ArrayList;
import java.util.List;

public final class HudRenderer {
    public record Box(Module module, int x, int y, int w, int h, float scale) {
        public boolean contains(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }

    private final Onex onex;
    public HudRenderer(Onex onex) { this.onex = onex; }

    /**
     * Draws the panels of the active game mode. With editing set, every enabled panel is listed
     * (hidden ones dimmed) and the returned boxes are used for dragging.
     */
    public List<Box> panels(Canvas c, int width, int height, boolean editing) {
        List<Box> boxes = new ArrayList<>();
        for (Module m : onex.modules.all()) {
            if (!m.hasHud()) continue;
            boolean run = onex.modules.running(m, onex.state.singleplayer || editing);
            if (!run) continue;
            HudLayouts.Element e = onex.layouts.get(onex.modules.activeMode, m);
            if (!e.visible && !editing) continue;
            List<Line> lines = m.lines();
            if (lines.isEmpty()) continue;
            int w = 40, h = 6;
            for (Line l : lines) {
                w = Math.max(w, c.textWidth(l.text()) + (l.icon() != null ? 18 : 0) + 8);
                h += rowHeight(l);
            }
            float scale = (float) (e.scale * onex.global.textSize.value);
            int sw = Math.round(w * scale), sh = Math.round(h * scale);
            int x = (int) Math.max(0, Math.min(width - sw, Math.round(e.x * width)));
            int y = (int) Math.max(0, Math.min(height - sh, Math.round(e.y * height)));
            panel(c, lines, x, y, w, h, scale, e.visible ? 1 : 0.35);
            boxes.add(new Box(m, x, y, sw, sh, scale));
        }
        return boxes;
    }

    private static int rowHeight(Line l) { return l.icon() != null ? 18 : l.bar() >= 0 ? 14 : 11; }

    private void panel(Canvas c, List<Line> lines, int x, int y, int w, int h, float scale, double fade) {
        Module colors = onex.modules.get("colors");
        int text = colors.enabled() ? colors.color("text") : Theme.WHITE;
        int border = colors.enabled() ? colors.color("border") : Theme.BORDER;
        c.push(x, y, scale);
        if (onex.global.hudBackground.value) {
            c.fill(0, 0, w, h, Theme.alpha(Theme.BLACK, onex.global.opacity.value * 0.8 * fade));
            c.outline(0, 0, w, h, Theme.alpha(border, fade));
        }
        int row = 3;
        for (Line l : lines) {
            int tx = 4;
            if (l.icon() != null) {
                c.item(l.icon(), 3, row);
                tx = 22;
            }
            c.text(l.text(), tx, row + (l.icon() != null ? 4 : 1), Theme.alpha(text, fade));
            if (l.bar() >= 0) {
                c.fill(4, row + 11, w - 8, 2, Theme.alpha(Theme.BORDER, fade));
                c.fill(4, row + 11, (int) ((w - 8) * l.bar()), 2, Theme.alpha(onex.global.accent.argb(), fade));
            }
            row += rowHeight(l);
        }
        c.pop();
    }

    /** Crosshair-independent overlays: markers, nametags, damage numbers, notifications. */
    public void overlays(Canvas c, int width, int height) {
        GameState s = onex.state;
        if (!s.inWorld) return;
        Module tags = onex.modules.get("nametags"), items = onex.modules.get("item_esp");
        for (GameState.Entity e : s.entities) {
            if (tags.enabled() && e.player() && e.visible()) {
                String t = e.name();
                if (tags.flag("health")) t += "  " + fmt(e.health()) + " HP";
                if (tags.flag("distance")) t += "  " + fmt(e.distance()) + " m";
                label(c, t, e, e.height() + 0.7, width, height, tags.color("color"));
            }
            if (onex.modules.running(items, s.singleplayer) && e.item() && e.distance() <= items.number("range")) {
                label(c, e.name(), e, e.height() + 0.3, width, height, items.color("color"));
            }
            marker(c, e, "cart", "cart_markers", e.type().endsWith("minecart"), width, height);
            marker(c, e, "crystal", "crystal_markers", e.type().equals("end_crystal"), width, height);
        }
        Module dmg = onex.modules.get("damage_indicators");
        if (dmg.enabled()) {
            for (DamageTracker.Mark m : onex.damage.marks) {
                double age = Math.max(0, (onex.now - m.born()) / (double) DamageTracker.LIFETIME);
                int[] p = Projection.toScreen(s, m.x(), m.y() + age * 0.6, m.z(), width, height);
                if (p == null) continue;
                String t = (m.amount() > 0 ? "+" : "") + fmt(m.amount());
                c.text(t, p[0] - c.textWidth(t) / 2, p[1], m.amount() > 0 ? dmg.color("heal") : dmg.color("color"));
            }
        }
    }

    private void marker(Canvas c, GameState.Entity e, String mode, String key, boolean matches, int width, int height) {
        Module m = onex.modules.get(mode + "." + key);
        if (matches && e.visible() && onex.modules.running(m, onex.state.singleplayer)) {
            label(c, "[ " + fmt(e.distance()) + " m ]", e, e.height() + 0.3, width, height, m.color("color"));
        }
    }

    private void label(Canvas c, String text, GameState.Entity e, double dy, int width, int height, int color) {
        int[] p = Projection.toScreen(onex.state, e.x(), e.y() + dy, e.z(), width, height);
        if (p == null || p[0] < 0 || p[1] < 0 || p[0] > width || p[1] > height) return;
        int w = c.textWidth(text);
        c.fill(p[0] - w / 2 - 2, p[1] - 2, w + 4, 12, Theme.alpha(Theme.BLACK, 0.6));
        c.text(text, p[0] - w / 2, p[1], color);
    }

    public void notifications(Canvas c, int width, int height) {
        int y = height - 40;
        for (var n : onex.notifications.active(onex.now)) {
            int w = c.textWidth(n.text()) + 12;
            c.fill(width - w - 4, y, w, 14, Theme.alpha(Theme.BLACK, onex.global.opacity.value));
            c.fill(width - w - 4, y, 2, 14, onex.global.accent.argb());
            c.text(n.text(), width - w + 2, y + 3, Theme.WHITE);
            y -= 16;
        }
    }

    public void crosshair(Canvas c, int width, int height) {
        Module m = onex.modules.get("crosshair");
        int cx = width / 2, cy = height / 2, size = (int) m.number("size"), gap = (int) m.number("gap"), color = m.color("color");
        switch (m.choice("style")) {
            case "Dot" -> c.fill(cx - size / 2, cy - size / 2, Math.max(1, size), Math.max(1, size), color);
            case "Circle" -> {
                int r = size + gap;
                for (int a = 0; a < 360; a += 10) {
                    c.fill(cx + (int) Math.round(Math.cos(Math.toRadians(a)) * r), cy + (int) Math.round(Math.sin(Math.toRadians(a)) * r), 1, 1, color);
                }
            }
            default -> {
                c.fill(cx - gap - size, cy, size, 1, color);
                c.fill(cx + gap + 1, cy, size, 1, color);
                c.fill(cx, cy - gap - size, 1, size, color);
                c.fill(cx, cy + gap + 1, 1, size, color);
            }
        }
    }
}
