package dev.onex.settings;

import java.util.List;

public final class GlobalSettings {
    public final Setting.Number guiScale = new Setting.Number("gui_scale", "GUI Scale", 1.0, 0.5, 2.0, 0.05);
    public final Setting.Number animationSpeed = new Setting.Number("animation_speed", "Animation Speed", 1.0, 0.25, 3.0, 0.25);
    public final Setting.Number opacity = new Setting.Number("opacity", "Interface Opacity", 0.95, 0.4, 1.0, 0.05);
    public final Setting.Color accent = new Setting.Color("accent", "Accent Color", 0);
    public final Setting.Number textSize = new Setting.Number("text_size", "HUD Text Size", 1.0, 0.5, 2.0, 0.05);
    public final Setting.Number volume = new Setting.Number("volume", "Sound Volume", 0.5, 0.0, 1.0, 0.05);
    public final Setting.Bool clickSounds = new Setting.Bool("click_sounds", "Click Sounds", true);
    public final Setting.Mode language = new Setting.Mode("language", "Language", "English", "Francais");
    public final Setting.Bool showDescriptions = new Setting.Bool("descriptions", "Card Descriptions", true);
    public final Setting.Bool hudBackground = new Setting.Bool("hud_background", "HUD Background", true);

    public List<Setting> all() {
        return List.of(guiScale, animationSpeed, opacity, accent, textSize, volume, clickSounds, language, showDescriptions, hudBackground);
    }
}
