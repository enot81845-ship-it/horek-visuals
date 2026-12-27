package dev.horek.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Сохранение конфигурации и пользовательских пресетов. */
public final class Configs {
    public static final String[] BUILTIN = {"По умолчанию", "Лёгкий (FPS)", "Неон"};

    private final Catalog catalog;
    private final Path dir;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public Configs(Catalog catalog, Path dir) {
        this.catalog = catalog;
        this.dir = dir;
    }

    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        for (Module m : catalog.modules) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            m.settings.values().forEach(s -> o.add(s.id, s.save()));
            root.add(m.id, o);
        }
        return root;
    }

    public void apply(JsonObject root) {
        for (Module m : catalog.modules) {
            m.reset();
            JsonElement e = root.get(m.id);
            if (e == null || !e.isJsonObject()) continue;
            JsonObject o = e.getAsJsonObject();
            JsonElement on = o.get("enabled");
            if (on != null && on.isJsonPrimitive() && on.getAsJsonPrimitive().isBoolean()) {
                m.enabled = on.getAsBoolean();
            }
            for (Setting s : m.settings.values()) {
                JsonElement v = o.get(s.id);
                if (v != null && !v.isJsonNull()) s.load(v);
            }
        }
    }

    private boolean write(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, gson.toJson(toJson()), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            System.err.println("[Horek] Не удалось сохранить " + file + ": " + e);
            return false;
        }
    }

    private boolean read(Path file) {
        if (!Files.isRegularFile(file)) return false;
        try {
            apply(JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject());
            return true;
        } catch (IOException | RuntimeException e) {
            System.err.println("[Horek] Повреждённый конфиг " + file + ": " + e);
            return false;
        }
    }

    public boolean save() { return write(dir.resolve("config.json")); }
    public boolean load() { return read(dir.resolve("config.json")); }

    public static String sanitize(String name) {
        String s = name.replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
        return s.length() > 24 ? s.substring(0, 24).trim() : s;
    }

    private Path preset(String name) { return dir.resolve("presets").resolve(sanitize(name) + ".json"); }

    public boolean savePreset(String name) {
        return !sanitize(name).isEmpty() && write(preset(name));
    }

    public boolean loadPreset(String name) {
        return !sanitize(name).isEmpty() && read(preset(name));
    }

    public boolean deletePreset(String name) {
        if (sanitize(name).isEmpty()) return false;
        try {
            return Files.deleteIfExists(preset(name));
        } catch (IOException e) {
            return false;
        }
    }

    public List<String> userPresets() {
        List<String> out = new ArrayList<>();
        Path p = dir.resolve("presets");
        if (!Files.isDirectory(p)) return out;
        try (Stream<Path> files = Files.list(p)) {
            files.map(f -> f.getFileName().toString())
                .filter(n -> n.endsWith(".json"))
                .map(n -> n.substring(0, n.length() - 5))
                .sorted()
                .forEach(out::add);
        } catch (IOException e) {
            System.err.println("[Horek] Не удалось прочитать пресеты: " + e);
        }
        return out;
    }

    public void applyBuiltin(int index) {
        catalog.modules.forEach(Module::reset);
        if (index == 1) {
            for (String id : new String[] {"trail", "damageNumbers", "killEffect", "chinaHat", "vignette"}) {
                catalog.get(id).enabled = false;
            }
            catalog.get("hitParticles").num("count").set(8);
            catalog.get("hitParticles").bool("glow").value = false;
        } else if (index == 2) {
            for (String id : new String[] {"trail", "chinaHat", "crosshair", "vignette", "keystrokes"}) {
                catalog.get(id).enabled = true;
            }
            catalog.get("theme").color("accent").argb = 0xFFFF3DCB;
            catalog.get("theme").color("accent2").argb = 0xFF2BF5FF;
            catalog.get("jumpCircles").color("color").rainbow = true;
            catalog.get("trail").color("color").rainbow = true;
            catalog.get("chinaHat").color("color").rainbow = true;
            catalog.get("hitParticles").num("count").set(32);
        }
    }
}
