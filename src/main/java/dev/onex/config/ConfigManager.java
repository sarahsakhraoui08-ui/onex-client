package dev.onex.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.gamemodes.GameMode;
import dev.onex.hud.HudLayouts;
import dev.onex.settings.Setting;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class ConfigManager {
    private static final Pattern PROFILE_NAME = Pattern.compile("[A-Za-z0-9 _-]{1,32}");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Onex onex;
    private final Path directory;

    public ConfigManager(Onex onex, Path directory) {
        this.onex = onex;
        this.directory = directory;
    }

    private Path mainFile() { return directory.resolve("config.json"); }

    public static boolean validName(String name) { return PROFILE_NAME.matcher(name).matches() && !name.isBlank(); }

    private Path profile(String name) {
        if (!validName(name)) throw new IllegalArgumentException("Invalid profile name");
        return directory.resolve("profiles").resolve(name + ".json");
    }

    public boolean save() { return write(mainFile()); }
    public boolean load() { return read(mainFile()); }
    public boolean saveProfile(String name) { return validName(name) && write(profile(name)); }
    public boolean loadProfile(String name) { return validName(name) && read(profile(name)); }

    public boolean deleteProfile(String name) {
        try {
            return validName(name) && Files.deleteIfExists(profile(name));
        } catch (IOException e) {
            return false;
        }
    }

    public List<String> profiles() {
        try (Stream<Path> files = Files.list(directory.resolve("profiles"))) {
            return files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5)).filter(ConfigManager::validName).sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    public void resetAll() {
        onex.modules.all().forEach(Module::reset);
        onex.global.all().forEach(Setting::reset);
        onex.layouts.clear();
        onex.modules.activeMode = GameMode.SWORD;
    }

    private boolean write(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(serialize()), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** A missing file leaves everything as it is. A damaged file is copied aside and ignored. */
    private boolean read(Path file) {
        if (!Files.exists(file)) return false;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            resetAll();
            apply(root);
            return true;
        } catch (IOException | RuntimeException e) {
            try {
                Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // the original file is still in place
            }
            return false;
        }
    }

    private JsonObject serialize() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.addProperty("activeMode", onex.modules.activeMode.id);
        root.add("global", writeSettings(onex.global.all()));
        JsonObject modules = new JsonObject();
        for (Module m : onex.modules.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled());
            o.addProperty("key", m.key);
            o.add("settings", writeSettings(m.settings));
            modules.add(m.key(), o);
        }
        root.add("modules", modules);
        JsonObject layouts = new JsonObject();
        for (GameMode mode : GameMode.values()) {
            JsonObject perMode = new JsonObject();
            for (Map.Entry<String, HudLayouts.Element> entry : onex.layouts.of(mode).entrySet()) {
                perMode.add(entry.getKey(), GSON.toJsonTree(entry.getValue()));
            }
            layouts.add(mode.id, perMode);
        }
        root.add("layouts", layouts);
        return root;
    }

    private static JsonObject writeSettings(List<Setting> settings) {
        JsonObject o = new JsonObject();
        for (Setting s : settings) o.add(s.id, s.write());
        return o;
    }

    private static void readSettings(JsonElement json, List<Setting> settings) {
        if (json == null || !json.isJsonObject()) return;
        for (Setting s : settings) {
            JsonElement value = json.getAsJsonObject().get(s.id);
            if (value != null) s.read(value);
        }
    }

    private void apply(JsonObject root) {
        if (root.has("activeMode")) onex.modules.activeMode = GameMode.byId(root.get("activeMode").getAsString(), GameMode.SWORD);
        readSettings(root.get("global"), onex.global.all());
        if (root.has("modules")) {
            JsonObject modules = root.getAsJsonObject("modules");
            for (Module m : onex.modules.all()) {
                JsonObject o = modules.getAsJsonObject(m.key());
                if (o == null) continue;
                readSettings(o.get("settings"), m.settings);
                if (o.has("key")) m.key = o.get("key").getAsInt();
                if (o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean());
            }
        }
        if (root.has("layouts")) {
            JsonObject layouts = root.getAsJsonObject("layouts");
            for (GameMode mode : GameMode.values()) {
                JsonObject perMode = layouts.getAsJsonObject(mode.id);
                if (perMode == null) continue;
                for (Map.Entry<String, JsonElement> entry : perMode.entrySet()) {
                    HudLayouts.Element e = GSON.fromJson(entry.getValue(), HudLayouts.Element.class);
                    if (e == null || !Double.isFinite(e.x) || !Double.isFinite(e.y) || !Double.isFinite(e.scale)) continue;
                    e.x = Math.max(0, Math.min(1, e.x));
                    e.y = Math.max(0, Math.min(1, e.y));
                    e.scale = Math.max(HudLayouts.MIN_SCALE, Math.min(HudLayouts.MAX_SCALE, e.scale));
                    onex.layouts.of(mode).put(entry.getKey(), e);
                }
            }
        }
    }
}
