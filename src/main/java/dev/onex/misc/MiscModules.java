package dev.onex.misc;

import dev.onex.client.Category;
import dev.onex.client.Module;
import dev.onex.client.Onex;
import dev.onex.settings.Setting;

public final class MiscModules {
    public static void register(Onex o) {
        o.modules.register(new Module(Category.MISC, null, "notifications", "Notifications",
                "Shows a short message when a module is toggled by keybind.", true))
                .add(new Setting.Number("seconds", "Duration (s)", 2, 1, 8, 1));
    }
}
