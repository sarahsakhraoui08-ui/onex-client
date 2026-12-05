package dev.onex.gui;

import dev.onex.client.Category;
import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.config.ConfigManager;
import dev.onex.gamemodes.GameMode;
import dev.onex.misc.Lang;
import dev.onex.settings.Setting;
import dev.onex.utilities.Canvas;
import dev.onex.utilities.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * Immediate-mode ClickGUI. Each frame rebuilds a list of clickable regions, so what is drawn
 * and what can be clicked always match.
 */
public final class ClickGui {
    public interface Host {
        String keyName(int code);
        void openHudEditor();
        void close();
        void clickSound();
    }

    private static final int W = 440, H = 260, SIDE = 92, TOP = 30, PANEL = 150;
    private static final int KEY_ESCAPE = 256, KEY_ENTER = 257, KEY_BACKSPACE = 259, KEY_DELETE = 261;

    private record Region(int x, int y, int w, int h, IntConsumer action) {}

    private final Onex onex;
    private final ConfigManager config;
    private final Host host;
    private final List<Region> regions = new ArrayList<>();
    private final Map<String, Double> anim = new HashMap<>();

    // GUI state, kept between openings
    private Category category = Category.COMBAT;
    private boolean selectingMode = true, searching, naming;
    private String query = "", profileName = "", status = "";
    private Module selected, binding;
    private int scroll, panelScroll, contentHeight, panelHeight;
    private double openness;
    private long lastFrame;

    private int originX, originY, mouseX, mouseY;
    private float scale = 1;
    private int[] clip;

    public ClickGui(Onex onex, ConfigManager config, Host host) {
        this.onex = onex;
        this.config = config;
        this.host = host;
    }

    public void opened() {
        openness = 0;
        lastFrame = 0;
        binding = null;
        naming = false;
    }

    private double approach(String key, double target, double dt) {
        double v = anim.getOrDefault(key, target);
        v += (target - v) * Math.min(1, dt * 14 * onex.global.animationSpeed.value);
        anim.put(key, v);
        return v;
    }

    private double dt;

    public void render(Canvas c, int screenW, int screenH, int rawMouseX, int rawMouseY, long now) {
        dt = lastFrame == 0 ? 0.016 : Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        Lang.french = onex.global.language.index == 1;
        openness += (1 - openness) * Math.min(1, dt * 12 * onex.global.animationSpeed.value);
        // never let the window leave the screen, whatever the scale setting says
        scale = (float) Math.min(onex.global.guiScale.value, Math.min(screenW / (double) (W + 8), screenH / (double) (H + 8)));
        originX = Math.round((screenW - W * scale) / 2);
        originY = Math.round((screenH - H * scale) / 2 + (float) (1 - openness) * 12);
        mouseX = (int) ((rawMouseX - originX) / scale);
        mouseY = (int) ((rawMouseY - originY) / scale);
        regions.clear();
        clip = null;

        c.push(originX, originY, scale);
        c.fill(-3, -3, W + 6, H + 6, 0x40000000);
        c.fill(0, 0, W, H, Theme.alpha(Theme.BLACK, onex.global.opacity.value * openness));
        c.outline(0, 0, W, H, Theme.BORDER);
        sidebar(c);
        header(c);
        int right = selected != null ? PANEL : 0;
        content(c, SIDE + 6, TOP + 4, W - SIDE - 12 - right, H - TOP - 18);
        if (selected != null) panel(c, W - PANEL, TOP, PANEL, H - TOP - 14);
        c.text(c.trim(status, W - SIDE - 12), SIDE + 6, H - 11, Theme.MUTED);
        c.pop();
    }

    private boolean hover(int x, int y, int w, int h) {
        if (clip != null && (mouseY < clip[1] || mouseY >= clip[1] + clip[3] || mouseX < clip[0] || mouseX >= clip[0] + clip[2])) return false;
        return mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
    }

    private void region(int x, int y, int w, int h, IntConsumer action) {
        if (clip != null) {
            int top = Math.max(y, clip[1]), bottom = Math.min(y + h, clip[1] + clip[3]);
            if (bottom <= top) return;
            y = top;
            h = bottom - top;
        }
        regions.add(new Region(x, y, w, h, action));
    }

    private void button(Canvas c, String label, int x, int y, int w, boolean active, IntConsumer action) {
        c.fill(x, y, w, 15, hover(x, y, w, 15) ? Theme.HOVER : Theme.GRAY);
        c.outline(x, y, w, 15, active ? onex.global.accent.argb() : Theme.BORDER);
        c.text(c.trim(label, w - 6), x + 4, y + 4, Theme.WHITE);
        region(x, y, w, 15, action);
    }

    private void sidebar(Canvas c) {
        c.fill(1, 1, SIDE - 1, H - 2, Theme.alpha(Theme.GRAY, onex.global.opacity.value));
        c.logo(6, 5, 18);
        c.text("ONEX", 28, 6, Theme.WHITE);
        c.text("CLIENT", 28, 16, Theme.ACCENT);
        int y = TOP + 4;
        for (Category cat : Category.values()) {
            boolean active = cat == category;
            double t = approach("side." + cat, active ? 1 : hover(1, y, SIDE - 2, 20) ? 0.4 : 0, dt);
            c.fill(1, y, SIDE - 1, 20, Theme.alpha(Theme.HOVER, t));
            if (active) c.fill(1, y, 2, 20, onex.global.accent.argb());
            c.text(Lang.tr(cat.title), 9, y + 6, active ? Theme.WHITE : Theme.ACCENT);
            region(1, y, SIDE - 2, 20, b -> select(cat));
            y += 22;
        }
    }

    private void select(Category cat) {
        if (cat == Category.HUD_EDITOR) {
            host.openHudEditor();
            return;
        }
        category = cat;
        selected = null;
        binding = null;
        searching = naming = false;
        query = "";
        scroll = 0;
        if (cat == Category.COMBAT) selectingMode = true;
    }

    private void header(Canvas c) {
        int x = SIDE + 6, w = W - SIDE - 12;
        c.fill(x, 7, w, 17, Theme.GRAY);
        c.outline(x, 7, w, 17, searching ? onex.global.accent.argb() : Theme.BORDER);
        String shown = query.isEmpty() && !searching ? Lang.tr("Search...") : query + (searching ? "_" : "");
        c.text(c.trim(shown, w - 10), x + 5, 12, query.isEmpty() ? Theme.MUTED : Theme.WHITE);
        region(x, 7, w, 17, b -> { searching = true; naming = false; });
    }

    private void content(Canvas c, int x, int y, int w, int h) {
        c.clip(x, y, w, h);
        clip = new int[]{x, y, w, h};
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - h)));
        int top = y - scroll, end;
        if (!query.isEmpty()) end = cards(c, onex.modules.search(query), x, top, w, true);
        else if (category == Category.COMBAT && selectingMode) end = modeSelector(c, x, top, w);
        else if (category == Category.SETTINGS) end = settingsPage(c, x, top, w);
        else if (category == Category.MISC) end = miscPage(c, x, top, w);
        else {
            if (category == Category.COMBAT) {
                button(c, "< " + Lang.tr("Back"), x, top, 56, false, b -> { selectingMode = true; selected = null; scroll = 0; });
                c.text(onex.modules.activeMode.title, x + 64, top + 4, Theme.WHITE);
                top += 20;
            }
            end = cards(c, onex.modules.list(category, onex.modules.activeMode), x, top, w, false);
        }
        contentHeight = end - (y - scroll);
        clip = null;
        c.unclip();
    }

    private int modeSelector(Canvas c, int x, int y, int w) {
        c.text(Lang.tr("Game Mode Selector"), x, y + 2, Theme.ACCENT);
        y += 16;
        int cw = (w - 4) / 2, i = 0;
        for (GameMode mode : GameMode.values()) {
            int cx = x + (i % 2) * (cw + 4), cy = y + (i / 2) * 36;
            boolean active = mode == onex.modules.activeMode;
            c.fill(cx, cy, cw, 32, hover(cx, cy, cw, 32) ? Theme.HOVER : Theme.GRAY);
            c.outline(cx, cy, cw, 32, active ? onex.global.accent.argb() : Theme.BORDER);
            c.text(mode.title, cx + 8, cy + 7, Theme.WHITE);
            long on = onex.modules.list(Category.COMBAT, mode).stream().filter(Module::enabled).count();
            c.text(on + " / " + onex.modules.list(Category.COMBAT, mode).size() + " " + Lang.tr("Enabled"), cx + 8, cy + 19, Theme.MUTED);
            region(cx, cy, cw, 32, b -> {
                onex.modules.activeMode = mode;
                selectingMode = false;
                selected = null;
                scroll = 0;
            });
            i++;
        }
        return y + ((i + 1) / 2) * 36;
    }

    private int cards(Canvas c, List<Module> modules, int x, int y, int w, boolean showOrigin) {
        boolean desc = onex.global.showDescriptions.value;
        int h = desc ? 30 : 20;
        for (Module m : modules) {
            c.fill(x, y, w, h, hover(x, y, w, h) ? Theme.HOVER : Theme.GRAY);
            c.outline(x, y, w, h, m == selected ? onex.global.accent.argb() : Theme.BORDER);
            String name = showOrigin ? m.name + " - " + (m.mode == null ? m.category.title : m.mode.title) : m.name;
            c.text(c.trim(name, w - 40), x + 7, y + 6, Theme.WHITE);
            if (desc) c.text(c.trim(m.description, w - 40), x + 7, y + 18, Theme.MUTED);
            region(x, y, w, h, b -> { selected = m; panelScroll = 0; binding = null; });
            toggle(c, m.key(), m.enabled(), x + w - 28, y + h / 2 - 5, b -> m.toggle());
            y += h + 3;
        }
        if (modules.isEmpty()) {
            c.text("No modules found", x + 4, y + 4, Theme.MUTED);
            y += 16;
        }
        return y;
    }

    private void toggle(Canvas c, String key, boolean on, int x, int y, IntConsumer action) {
        double t = approach("toggle." + key, on ? 1 : 0, dt);
        c.fill(x, y, 22, 10, Theme.mix(Theme.BORDER, onex.global.accent.argb(), t));
        c.fill(x + 1 + (int) Math.round(12 * t), y + 1, 8, 8, Theme.mix(Theme.WHITE, Theme.BLACK, t));
        region(x, y, 22, 10, action);
    }

    /** Left click steps up, right click steps down. */
    private int settingRows(Canvas c, List<Setting> settings, int x, int y, int w) {
        for (Setting s : settings) {
            c.fill(x, y, w, 16, hover(x, y, w, 16) ? Theme.HOVER : Theme.GRAY);
            String value = s instanceof Setting.Number ? "< " + s.display() + " >" : s.display();
            int vw = c.textWidth(value);
            c.text(c.trim(s.name, w - vw - 12), x + 4, y + 4, Theme.ACCENT);
            c.text(value, x + w - vw - 4, y + 4, s instanceof Setting.Color col ? col.argb() : Theme.WHITE);
            region(x, y, w, 16, b -> {
                s.step(b == 1 ? -1 : 1);
                // numbers: the left part of the "< value >" control always decreases
                if (s instanceof Setting.Number && b == 0 && mouseX >= x + w - vw - 4 && mouseX < x + w - vw + 8) {
                    s.step(-1);
                    s.step(-1);
                }
            });
            y += 18;
        }
        return y;
    }

    private void panel(Canvas c, int x, int y, int w, int h) {
        Module m = selected;
        c.fill(x, y, w - 1, h, Theme.alpha(Theme.GRAY, onex.global.opacity.value));
        c.fill(x, y, 1, h, Theme.BORDER);
        c.clip(x, y, w - 1, h);
        clip = new int[]{x, y, w - 1, h};
        panelScroll = Math.max(0, Math.min(panelScroll, Math.max(0, panelHeight - h)));
        int top = y + 5 - panelScroll, px = x + 6, pw = w - 13;
        c.text(c.trim(m.name, pw - 12), px, top, Theme.WHITE);
        c.text("x", px + pw - 6, top, Theme.ACCENT);
        region(px + pw - 10, top - 2, 12, 12, b -> { selected = null; binding = null; });
        top += 13;
        for (String line : wrap(c, m.description, pw)) {
            c.text(line, px, top, Theme.MUTED);
            top += 10;
        }
        top += 4;
        c.text(Lang.tr("Enabled"), px, top + 1, Theme.ACCENT);
        toggle(c, "panel." + m.key(), m.enabled(), px + pw - 22, top, b -> m.toggle());
        top += 16;
        String bind = binding == m ? Lang.tr("Press a key") : Lang.tr("Keybind") + ": " + (m.key == Module.NO_KEY ? "-" : host.keyName(m.key));
        button(c, bind, px, top, pw, binding == m, b -> { binding = m; searching = false; });
        top += 19;
        top = settingRows(c, m.settings, px, top, pw);
        button(c, Lang.tr("Reset to default"), px, top, pw, false, b -> m.reset());
        top += 20;
        panelHeight = top - (y - panelScroll);
        clip = null;
        c.unclip();
    }

    private static List<String> wrap(Canvas c, String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && c.textWidth(line + " " + word) > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    private void report(boolean ok, String success) { status = ok ? success : "Failed: " + success.toLowerCase(); }

    private int settingsPage(Canvas c, int x, int y, int w) {
        y = settingRows(c, onex.global.all(), x, y, w) + 4;
        button(c, Lang.tr("Save Configuration"), x, y, w, false, bt -> report(config.save(), "Configuration saved"));
        button(c, Lang.tr("Load Configuration"), x, y + 18, w, false, bt -> report(config.load(), "Configuration loaded"));
        button(c, Lang.tr("Reset Configuration"), x, y + 36, w, false, bt -> {
            config.resetAll();
            status = "Reset to defaults (not saved yet)";
        });
        y += 36;
        y += 22;
        c.text(Lang.tr("Keybind Manager"), x, y, Theme.ACCENT);
        y += 13;
        List<Module> bound = onex.modules.all().stream().filter(m -> m.key != Module.NO_KEY).toList();
        if (bound.isEmpty()) {
            c.text("No module keybinds yet. Open a module to add one.", x, y, Theme.MUTED);
            y += 12;
        }
        for (Module m : bound) {
            String where = m.mode == null ? "" : " (" + m.mode.title + ")";
            button(c, m.name + where + ": " + host.keyName(m.key) + "  [click to clear]", x, y, w, false, b -> m.key = Module.NO_KEY);
            y += 17;
        }
        c.text("Open ONEX: change it in Options > Controls.", x, y + 2, Theme.MUTED);
        return y + 14;
    }

    private int miscPage(Canvas c, int x, int y, int w) {
        y = cards(c, onex.modules.list(Category.MISC, null), x, y, w, false) + 4;
        c.text(Lang.tr("Profiles"), x, y, Theme.ACCENT);
        y += 13;
        String shown = naming ? profileName + "_" : profileName.isEmpty() ? "New profile name..." : profileName;
        button(c, shown, x, y, w - 74, naming, b -> { naming = true; searching = false; });
        button(c, "Save as", x + w - 70, y, 70, false, b -> saveProfile());
        y += 19;
        for (String name : config.profiles()) {
            button(c, name, x, y, w - 96, false, b -> report(config.loadProfile(name), "Loaded " + name));
            button(c, "Overwrite", x + w - 92, y, 54, false, b -> report(config.saveProfile(name), "Saved " + name));
            button(c, "Del", x + w - 34, y, 34, false, b -> report(config.deleteProfile(name), "Deleted " + name));
            y += 18;
        }
        c.text("Sounds, language and interface options are in Settings.", x, y + 2, Theme.MUTED);
        return y + 14;
    }

    private void saveProfile() {
        if (!ConfigManager.validName(profileName)) {
            status = "Use 1-32 letters, digits, spaces, - or _";
            return;
        }
        report(config.saveProfile(profileName), "Saved " + profileName);
        profileName = "";
        naming = false;
    }

    public void mouseDown(double rawX, double rawY, int button) {
        mouseX = (int) ((rawX - originX) / scale);
        mouseY = (int) ((rawY - originY) / scale);
        if (binding != null) {
            binding = null;
            return;
        }
        searching = false;
        naming = false;
        // later regions are drawn on top
        for (int i = regions.size() - 1; i >= 0; i--) {
            Region r = regions.get(i);
            if (mouseX >= r.x && mouseY >= r.y && mouseX < r.x + r.w && mouseY < r.y + r.h) {
                r.action.accept(button);
                if (onex.global.clickSounds.value) host.clickSound();
                return;
            }
        }
    }

    public void scroll(double amount) {
        if (selected != null && mouseX >= W - PANEL) panelScroll -= (int) Math.round(amount * 18);
        else scroll -= (int) Math.round(amount * 18);
    }

    /** Returns true when the key was consumed. openKey closes the GUI again. */
    public boolean key(int code, int openKey) {
        if (binding != null) {
            binding.key = code == KEY_ESCAPE || code == KEY_DELETE || code == openKey ? Module.NO_KEY : code;
            binding = null;
            return true;
        }
        if (searching || naming) {
            if (code == KEY_ESCAPE) {
                if (searching) query = "";
                searching = naming = false;
            } else if (code == KEY_ENTER) {
                if (naming) saveProfile();
                searching = false;
            } else if (code == KEY_BACKSPACE) {
                if (naming && !profileName.isEmpty()) profileName = profileName.substring(0, profileName.length() - 1);
                if (searching && !query.isEmpty()) query = query.substring(0, query.length() - 1);
            }
            return true;
        }
        if (code == KEY_ESCAPE || code == openKey) {
            host.close();
            return true;
        }
        return false;
    }

    public void type(String chars) {
        if (searching && query.length() < 40) {
            query += chars;
            scroll = 0;
        } else if (naming && ConfigManager.validName(profileName + chars + "x")) {
            profileName += chars;
        }
    }

    public Module selected() { return selected; }
}
