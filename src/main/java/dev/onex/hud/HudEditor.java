package dev.onex.hud;

import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.misc.Lang;
import dev.onex.utilities.Canvas;
import dev.onex.utilities.Theme;
import java.util.List;

/** Drag to move, scroll or drag the corner to resize, right click to hide. */
public final class HudEditor {
    private static final String[] BUTTONS = {"< Mode", "Mode >", "Preview", "Save", "Load", "Reset", "Done"};
    private final Onex onex;
    private final HudRenderer renderer;
    private final Runnable save, load, close;
    private List<HudRenderer.Box> boxes = List.of();
    private Module dragging;
    private boolean resizing, preview;
    private double offsetX, offsetY;
    private int width = 1, height = 1;

    public HudEditor(Onex onex, Runnable save, Runnable load, Runnable close) {
        this.onex = onex;
        this.renderer = new HudRenderer(onex);
        this.save = save;
        this.load = load;
        this.close = close;
    }

    private int buttonX(int i) { return width / 2 - BUTTONS.length * 50 / 2 + i * 50; }

    public void render(Canvas c, int width, int height, int mouseX, int mouseY) {
        this.width = width;
        this.height = height;
        if (!preview) c.fill(0, 0, width, height, 0x90000000);
        boxes = renderer.panels(c, width, height, !preview);
        if (preview) {
            c.text("Preview - press any key or click to return", 6, height - 12, Theme.ACCENT);
            return;
        }
        for (HudRenderer.Box b : boxes) {
            boolean hover = b.contains(mouseX, mouseY) || b.module() == dragging;
            c.outline(b.x() - 1, b.y() - 1, b.w() + 2, b.h() + 2, hover ? onex.global.accent.argb() : Theme.BORDER);
            c.fill(b.x() + b.w() - 4, b.y() + b.h() - 4, 4, 4, onex.global.accent.argb());
            if (hover) c.text(b.module().name, b.x(), Math.max(0, b.y() - 10), Theme.ACCENT);
        }
        int y = height - 22;
        for (int i = 0; i < BUTTONS.length; i++) {
            c.fill(buttonX(i), y, 48, 16, Theme.GRAY);
            c.outline(buttonX(i), y, 48, 16, Theme.BORDER);
            String label = BUTTONS[i].equals("Preview") ? Lang.tr("Preview") : BUTTONS[i];
            c.text(label, buttonX(i) + 24 - c.textWidth(label) / 2, y + 4, Theme.WHITE);
        }
        String title = "HUD Editor - " + onex.modules.activeMode.title;
        c.text(title, width / 2 - c.textWidth(title) / 2, height - 34, Theme.WHITE);
        if (boxes.isEmpty()) {
            String hint = "Enable modules in the ClickGUI to place them here";
            c.text(hint, width / 2 - c.textWidth(hint) / 2, height / 2, Theme.ACCENT);
        }
    }

    public void mouseDown(double mx, double my, int button) {
        if (preview) { preview = false; return; }
        if (my >= height - 22 && my < height - 6) {
            for (int i = 0; i < BUTTONS.length; i++) {
                if (mx >= buttonX(i) && mx < buttonX(i) + 48) { press(i); return; }
            }
        }
        for (int i = boxes.size() - 1; i >= 0; i--) {
            HudRenderer.Box b = boxes.get(i);
            if (!b.contains(mx, my)) continue;
            HudLayouts.Element e = onex.layouts.get(onex.modules.activeMode, b.module());
            if (button == 1) { e.visible = !e.visible; return; }
            dragging = b.module();
            resizing = mx >= b.x() + b.w() - 6 && my >= b.y() + b.h() - 6;
            offsetX = mx - b.x();
            offsetY = my - b.y();
            return;
        }
    }

    private void press(int i) {
        var modes = dev.onex.gamemodes.GameMode.values();
        int current = onex.modules.activeMode.ordinal();
        switch (i) {
            case 0 -> onex.modules.activeMode = modes[Math.floorMod(current - 1, modes.length)];
            case 1 -> onex.modules.activeMode = modes[(current + 1) % modes.length];
            case 2 -> preview = true;
            case 3 -> save.run();
            case 4 -> load.run();
            case 5 -> onex.layouts.reset(onex.modules.activeMode);
            default -> close.run();
        }
    }

    public void mouseDrag(double mx, double my) {
        if (dragging == null) return;
        HudLayouts.Element e = onex.layouts.get(onex.modules.activeMode, dragging);
        for (HudRenderer.Box b : boxes) {
            if (b.module() != dragging) continue;
            if (resizing) {
                double natural = b.w() / (double) b.scale();
                resize(e, (mx - b.x()) / natural / onex.global.textSize.value);
            } else {
                e.x = Math.max(0, Math.min(width - b.w(), mx - offsetX)) / width;
                e.y = Math.max(0, Math.min(height - b.h(), my - offsetY)) / height;
            }
        }
    }

    public void mouseUp() { dragging = null; }
    public void key() { preview = false; }
    public boolean previewing() { return preview; }

    public void scroll(double mx, double my, double amount) {
        for (int i = boxes.size() - 1; i >= 0; i--) {
            if (!boxes.get(i).contains(mx, my)) continue;
            HudLayouts.Element e = onex.layouts.get(onex.modules.activeMode, boxes.get(i).module());
            resize(e, e.scale + Math.signum(amount) * 0.1);
            return;
        }
    }

    private static void resize(HudLayouts.Element e, double scale) {
        e.scale = Math.max(HudLayouts.MIN_SCALE, Math.min(HudLayouts.MAX_SCALE, scale));
    }
}
