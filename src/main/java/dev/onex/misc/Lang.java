package dev.onex.misc;

import java.util.Map;

/** Interface strings. Module names and descriptions are English only. */
public final class Lang {
    private static final Map<String, String> FR = Map.ofEntries(
            Map.entry("Combat", "Combat"), Map.entry("Movement", "Mouvement"), Map.entry("Player", "Joueur"),
            Map.entry("Render", "Rendu"), Map.entry("World", "Monde"), Map.entry("Exploits", "Diagnostics"),
            Map.entry("Misc", "Divers"), Map.entry("Settings", "Parametres"), Map.entry("HUD Editor", "Editeur HUD"),
            Map.entry("Search...", "Rechercher..."), Map.entry("Enabled", "Active"), Map.entry("Keybind", "Touche"),
            Map.entry("Reset to default", "Reinitialiser"), Map.entry("Game Mode Selector", "Choix du mode"),
            Map.entry("Back", "Retour"), Map.entry("Save Configuration", "Enregistrer"),
            Map.entry("Load Configuration", "Charger"), Map.entry("Reset Configuration", "Tout reinitialiser"),
            Map.entry("Profiles", "Profils"), Map.entry("Keybind Manager", "Gestion des touches"),
            Map.entry("Press a key", "Appuyez sur une touche"), Map.entry("Preview", "Apercu"));
    public static boolean french;

    public static String tr(String s) { return french ? FR.getOrDefault(s, s) : s; }
    private Lang() {}
}
