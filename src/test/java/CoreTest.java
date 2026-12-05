import dev.onex.client.Category;
import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.config.ConfigManager;
import dev.onex.events.Events;
import dev.onex.gamemodes.GameMode;
import dev.onex.gui.ClickGui;
import dev.onex.hud.HudEditor;
import dev.onex.hud.HudRenderer;
import dev.onex.utilities.Canvas;
import dev.onex.utilities.GameState;
import dev.onex.utilities.ItemInfo;
import dev.onex.utilities.Projection;
import dev.onex.world.WorldModules;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Random;

public final class CoreTest {
    static int checks;

    static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    static final class NullCanvas implements Canvas {
        int depth, clips;
        public void fill(int x, int y, int w, int h, int c) {}
        public void text(String t, int x, int y, int c) {}
        public int textWidth(String t) { return t.length() * 6; }
        public void clip(int x, int y, int w, int h) { clips++; }
        public void unclip() { clips--; }
        public void push(float x, float y, float s) { depth++; }
        public void pop() { depth--; }
        public void item(Object h, int x, int y) {}
        public void logo(int x, int y, int s) {}
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("onex");
        Onex onex = new Onex();
        ConfigManager config = new ConfigManager(onex, dir);
        NullCanvas canvas = new NullCanvas();

        for (Category c : Category.values()) {
            if (c == Category.COMBAT) {
                for (GameMode m : GameMode.values()) check(!onex.modules.list(c, m).isEmpty(), m + " has modules");
            } else if (c != Category.SETTINGS && c != Category.HUD_EDITOR) {
                check(!onex.modules.list(c, null).isEmpty(), c + " has modules");
            }
        }

        // every HUD module must produce rows on an empty state and on a populated one
        for (Module m : onex.modules.all()) if (m.hasHud()) m.lines();
        GameState s = onex.state;
        s.inWorld = true;
        s.health = 18;
        ItemInfo spear = new ItemInfo("netherite_spear", "Netherite Spear", 1, 10, 2031, Map.of("lunge", 3), null);
        s.mainHand = spear;
        for (int i = 0; i < 36; i++) s.inventory.add(ItemInfo.EMPTY);
        s.inventory.set(10, new ItemInfo("totem_of_undying", "Totem of Undying", 1, 0, 0, Map.of(), null));
        GameState.Entity enemy = new GameState.Entity(7, "Zombie", "zombie", 0, 0, 3, 2, 20, 20, 3, true, false);
        s.entities.add(enemy);
        s.target = enemy;
        s.effects.add(new GameState.Effect("Speed", 1, 1200));
        for (Module m : onex.modules.all()) if (m.hasHud()) check(!m.lines().isEmpty(), m.key() + " rows");
        check(onex.modules.get("spear.spear").lines().get(1).text().equals("Lunge: level 3"), "lunge");
        check(s.count("totem_of_undying") == 1, "totem count");
        check(s.find("spear") == spear, "find by suffix");

        // statistics are per game mode
        onex.modules.activeMode = GameMode.SWORD;
        onex.events.post(new Events.Tick(s, 1000));
        onex.events.post(new Events.LeftClick(1000));
        onex.events.post(new Events.LeftClick(1100));
        check(onex.stats().leftCps(1500) == 2, "cps");
        check(onex.stats().leftCps(2050) == 1, "cps window");
        onex.events.post(new Events.Attack(7, 1200));
        s.entities.set(0, new GameState.Entity(7, "Zombie", "zombie", 0, 0, 3, 2, 13, 20, 3, true, false));
        onex.events.post(new Events.Tick(s, 1250));
        check(onex.stats().hits == 1 && onex.stats().combo == 1, "hit confirmed");
        check(onex.damage.marks.size() == 1, "damage mark");
        check(onex.stats(GameMode.AXE).hits == 0, "stats isolated");
        s.health = 15;
        onex.events.post(new Events.Tick(s, 1300));
        check(onex.stats().combo == 0 && onex.stats().damageTaken == 3, "combo reset on damage");

        // movement
        s.onGround = true;
        onex.events.post(new Events.Tick(s, 1350));
        s.onGround = false;
        s.velY = 0.42;
        s.x += 1;
        onex.events.post(new Events.Tick(s, 1400));
        check(onex.movement.jumps == 1 && Math.abs(onex.movement.distance - 1) < 1e-9, "jump and distance");

        // independent profiles per mode and persistence
        Module swordStats = onex.modules.get("sword.stats"), axeStats = onex.modules.get("axe.stats");
        swordStats.setEnabled(true);
        check(!axeStats.enabled(), "modes independent");
        swordStats.key = 82;
        onex.modules.get("sword.cps").setting("right").step(1);
        onex.layouts.get(GameMode.SWORD, swordStats).x = 0.4;
        onex.layouts.get(GameMode.AXE, swordStats).x = 0.7;
        onex.global.guiScale.set(1.25);
        check(config.save(), "save");
        config.resetAll();
        check(!swordStats.enabled() && swordStats.key == Module.NO_KEY, "reset");
        check(config.load(), "load");
        check(swordStats.enabled() && swordStats.key == 82, "module restored");
        check(!onex.modules.get("sword.cps").flag("right"), "setting restored");
        check(onex.layouts.get(GameMode.SWORD, swordStats).x == 0.4 && onex.layouts.get(GameMode.AXE, swordStats).x == 0.7, "layouts restored");
        check(onex.global.guiScale.value == 1.25, "global restored");

        check(config.saveProfile("duel 1"), "profile save");
        check(config.profiles().contains("duel 1"), "profile listed");
        check(!config.saveProfile("../escape"), "path traversal rejected");
        swordStats.setEnabled(false);
        check(config.loadProfile("duel 1") && swordStats.enabled(), "profile load");
        check(config.deleteProfile("duel 1") && config.profiles().isEmpty(), "profile delete");

        Files.writeString(dir.resolve("config.json"), "{ not json");
        check(!config.load() && swordStats.enabled(), "damaged file ignored");
        check(Files.exists(dir.resolve("config.json.broken")), "damaged file kept");
        Files.writeString(dir.resolve("config.json"), "{\"global\":{\"gui_scale\":999,\"accent\":5},\"modules\":{}}");
        check(config.load() && onex.global.guiScale.value == 2.0, "out of range clamped");

        // singleplayer gating
        Module esp = onex.modules.get("item_esp");
        esp.setEnabled(true);
        check(!onex.modules.running(esp, false) && onex.modules.running(esp, true), "item esp gated");

        // HUD editor: drag, resize, hide
        config.resetAll();
        swordStats.setEnabled(true);
        s.singleplayer = true;
        HudEditor editor = new HudEditor(onex, () -> {}, () -> {}, () -> {});
        editor.render(canvas, 480, 270, 0, 0);
        HudRenderer.Box box = new HudRenderer(onex).panels(canvas, 480, 270, true).get(0);
        editor.mouseDown(box.x() + 2, box.y() + 2, 0);
        editor.mouseDrag(202, 102);
        editor.mouseUp();
        var element = onex.layouts.get(GameMode.SWORD, swordStats);
        check(Math.abs(element.x * 480 - 200) < 1 && Math.abs(element.y * 270 - 100) < 1, "drag");
        editor.render(canvas, 480, 270, 0, 0);
        editor.scroll(205, 105, 1);
        check(element.scale > 1, "scroll resize");
        editor.mouseDown(205, 105, 1);
        check(!element.visible, "hide");
        check(new HudRenderer(onex).panels(canvas, 480, 270, false).isEmpty(), "hidden not drawn");

        // projection: a point straight ahead is the screen centre, behind is rejected, right is right
        GameState cam = new GameState();
        int[] p = Projection.toScreen(cam, 0, 0, 5, 400, 200);
        check(p != null && p[0] == 200 && p[1] == 100, "projection centre");
        check(Projection.toScreen(cam, 0, 0, -5, 400, 200) == null, "projection behind");
        check(Projection.toScreen(cam, -1, 0, 5, 400, 200)[0] > 200, "facing south, -X is to the right");
        check(Projection.toScreen(cam, 0, 1, 5, 400, 200)[1] < 100, "up is up");
        check(WorldModules.clock(0).equals("06:00") && WorldModules.clock(18000).equals("00:00"), "clock");

        // GUI: random input must never throw or leave the canvas stacks unbalanced
        ClickGui gui = new ClickGui(onex, config, new ClickGui.Host() {
            public String keyName(int c) { return "K" + c; }
            public void openHudEditor() {}
            public void close() {}
            public void clickSound() {}
        });
        Random random = new Random(1);
        int[] keys = {256, 257, 259, 261, 65, 344};
        for (int i = 0; i < 30000; i++) {
            gui.render(canvas, 480, 270, random.nextInt(480), random.nextInt(270), 16L * i);
            switch (random.nextInt(6)) {
                case 0, 1, 2 -> gui.mouseDown(random.nextInt(480), random.nextInt(270), random.nextInt(2));
                case 3 -> gui.scroll(random.nextInt(11) - 5);
                case 4 -> gui.key(keys[random.nextInt(keys.length)], 344);
                default -> gui.type("a");
            }
            check(canvas.depth == 0 && canvas.clips == 0, "canvas balance");
        }
        System.out.println("All core checks passed: " + checks + " (" + onex.modules.all().size() + " modules)");
    }
}
