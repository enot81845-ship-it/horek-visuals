package dev.horek.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** Эффект или элемент HUD с набором настроек. */
public final class Module {
    public enum Category { WORLD, SCREEN, HUD, THEME }

    public final String id;
    public final String name;
    public final String description;
    public final Category category;
    public final Map<String, Setting> settings = new LinkedHashMap<>();
    private final boolean defaultEnabled;
    public boolean enabled;

    public Module(String id, String name, String description, Category category, boolean defaultEnabled) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.defaultEnabled = defaultEnabled;
        this.enabled = defaultEnabled;
    }

    public Module add(Setting s) {
        settings.put(s.id, s);
        return this;
    }

    /** Позиция HUD в долях экрана; меняется перетаскиванием. */
    public Module position(double x, double y) {
        Setting.Num px = new Setting.Num("x", "X", x, 0, 1, 0);
        Setting.Num py = new Setting.Num("y", "Y", y, 0, 1, 0);
        px.hidden = true;
        py.hidden = true;
        return add(px).add(py);
    }

    public Setting.Bool bool(String key) { return (Setting.Bool) require(key); }
    public Setting.Num num(String key) { return (Setting.Num) require(key); }
    public Setting.Color color(String key) { return (Setting.Color) require(key); }
    public Setting.Mode mode(String key) { return (Setting.Mode) require(key); }

    private Setting require(String key) {
        Setting s = settings.get(key);
        if (s == null) throw new IllegalArgumentException(id + ": нет настройки " + key);
        return s;
    }

    public void reset() {
        enabled = defaultEnabled;
        settings.values().forEach(Setting::reset);
    }
}
