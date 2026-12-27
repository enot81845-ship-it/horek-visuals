package dev.horek.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Тесты ядра без Minecraft и без тестовых библиотек. */
public final class CoreTest {
    private static int checks;

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("horek");
        Catalog catalog = new Catalog();
        Configs configs = new Configs(catalog, dir);

        // цвета
        for (int c : new int[] {0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFF8B7CFF, 0xFF000000, 0xFFFFFFFF}) {
            float[] h = ColorUtil.toHsv(c);
            check(ColorUtil.hsv(h[0], h[1], h[2], 255) == c, "hsv " + Integer.toHexString(c));
        }
        check(ColorUtil.lerp(0x00000000, 0xFFFFFFFF, 1) == 0xFFFFFFFF, "lerp");
        check(ColorUtil.withAlpha(0xFF123456, 0) == 0x00123456, "alpha");

        // слайдер
        Setting.Num n = new Setting.Num("n", "n", 1, 0, 2, 0.5);
        n.set(99);
        check(n.get() == 2, "clamp");
        n.set(0.74);
        check(n.get() == 0.5, "step");
        n.set(Double.NaN);
        check(n.get() == 0.5, "nan");

        // сохранение и загрузка
        catalog.get("trail").enabled = true;
        catalog.get("trail").color("color").argb = 0x7F010203;
        catalog.get("trail").color("color").rainbow = true;
        catalog.get("crosshair").mode("style").cycle(-1);
        catalog.get("zoom").num("factor").set(5);
        check(configs.save(), "save");
        check(configs.save(), "перезапись");
        String saved = configs.toJson().toString();
        catalog.modules.forEach(Module::reset);
        check(configs.load(), "load");
        check(configs.toJson().toString().equals(saved), "round trip");

        // повреждённые данные не роняют мод
        Files.writeString(dir.resolve("config.json"), "{ broken");
        check(!configs.load(), "broken file");
        Files.writeString(dir.resolve("config.json"),
            "{\"zoom\":{\"enabled\":\"x\",\"factor\":\"y\"},\"trail\":{\"color\":{\"argb\":\"zz\"}},\"theme\":5}");
        check(configs.load(), "wrong types");
        check(catalog.get("zoom").num("factor").get() == 3.0, "default after wrong type");

        // пресеты
        check(!configs.savePreset("../.."), "пустое имя после очистки");
        check(Configs.sanitize("../a/b").equals("ab"), "path traversal");
        check(configs.savePreset("Мой пвп"), "preset save");
        check(configs.userPresets().contains("Мой пвп"), "preset list");
        catalog.get("zoom").num("factor").set(8);
        check(configs.loadPreset("Мой пвп"), "preset load");
        check(catalog.get("zoom").num("factor").get() == 3.0, "preset value");
        check(configs.deletePreset("Мой пвп") && configs.userPresets().isEmpty(), "preset delete");
        for (int i = 0; i < Configs.BUILTIN.length; i++) configs.applyBuiltin(i);
        configs.applyBuiltin(1);
        check(!catalog.get("trail").enabled, "fps preset");

        // частицы
        Particles particles = new Particles();
        particles.burst(0, 0, 0, 5000, 3, -1, 0, 0.1f, 500, 1000);
        check(particles.all().size() == Particles.LIMIT, "limit");
        particles.update(1000);
        particles.update(1016);
        check(particles.all().stream().anyMatch(p -> p.x != 0), "motion");
        particles.update(1600);
        check(particles.all().isEmpty(), "expiry");

        // анимация и CPS
        Anim anim = new Anim(0);
        anim.update(1, 10, 0);
        for (int t = 16; t < 2000; t += 16) anim.update(1, 10, t);
        check(anim.get() == 1, "anim converges");
        ClickCounter clicks = new ClickCounter();
        for (int i = 0; i < 10; i++) {
            clicks.sample(true, i * 50);
            clicks.sample(true, i * 50 + 10);
            clicks.sample(false, i * 50 + 20);
        }
        check(clicks.cps(500) == 10, "cps");
        check(clicks.cps(5000) == 0, "cps expiry");

        // нет «мёртвых» переключателей: каждый модуль и настройка читаются клиентским кодом
        String sources;
        try (Stream<Path> files = Files.walk(Path.of("src/main/java/dev/horek"))) {
            sources = files.filter(p -> p.toString().endsWith(".java") && !p.toString().contains("core"))
                .map(p -> {
                    try {
                        return Files.readString(p);
                    } catch (IOException e) {
                        throw new AssertionError(e);
                    }
                }).collect(Collectors.joining());
        }
        for (Module m : catalog.modules) {
            check(sources.contains("\"" + m.id + "\""), "модуль не используется: " + m.id);
            for (Setting s : m.settings.values()) {
                check(sources.contains("\"" + s.id + "\""), "настройка не используется: " + m.id + "." + s.id);
            }
        }
        System.out.println("OK: " + checks + " проверок");
    }
}
