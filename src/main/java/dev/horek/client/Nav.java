package dev.horek.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.horek.events.Events;
import dev.horek.gps.Gps;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/** Связывает GPS и расписание с игрой. */
public final class Nav {
    private Nav() {}

    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("horek");
    private static final Path SCHEDULE = DIR.resolve("events.txt");
    public static final Events EVENTS = new Events(ZoneId.of("Europe/Moscow"));
    public static Gps gps;
    private static boolean wasDead;

    public static void init() {
        try {
            Files.createDirectories(DIR);
            if (!Files.exists(SCHEDULE)) Files.writeString(SCHEDULE,
                "# сервер;название;когда (время московское)\n# funtime;Название;18:00\n# reallyworld;Название;2026-12-31T20:00\n");
            EVENTS.load(SCHEDULE);
            gps = new Gps(DIR.resolve("points.tsv"));
        } catch (IOException e) {
            System.err.println("Horek: " + e);
        }
        ClientCommandRegistrationCallback.EVENT.register((d, access) -> d.register(literal("horek")
            .then(literal("add").then(argument("name", StringArgumentType.greedyString()).executes(c -> {
                var p = c.getSource().getPlayer();
                return add(c.getSource(), StringArgumentType.getString(c, "name"), p.getX(), p.getY(), p.getZ());
            })))
            .then(literal("go").then(argument("name", StringArgumentType.greedyString()).executes(c -> {
                String n = StringArgumentType.getString(c, "name");
                var found = gps.points().stream().filter(p -> p.name().equalsIgnoreCase(n)).findFirst();
                found.ifPresent(gps::select);
                return say(c.getSource(), found.isPresent() ? "Веду к: " + n : "Нет такой метки");
            })))
            .then(literal("del").then(argument("name", StringArgumentType.greedyString()).executes(c -> {
                String n = StringArgumentType.getString(c, "name");
                try {
                    for (var p : gps.points()) if (p.name().equalsIgnoreCase(n)) gps.remove(p);
                } catch (IOException e) {
                    return say(c.getSource(), "Не удалось сохранить");
                }
                return say(c.getSource(), "Удалено: " + n);
            })))
            .then(literal("list").executes(c -> {
                for (var p : gps.points())
                    say(c.getSource(), p.name() + ": " + (int) p.x() + " " + (int) p.y() + " " + (int) p.z());
                return 1;
            }))
            .then(literal("off").executes(c -> { gps.select(null); return 1; }))
            .then(literal("reload").executes(c -> {
                try {
                    EVENTS.load(SCHEDULE);
                } catch (IOException e) {
                    return say(c.getSource(), "Не удалось прочитать events.txt");
                }
                return say(c.getSource(), "Расписание загружено, ошибок: " + EVENTS.errors().size());
            }))));
    }

    private static int say(FabricClientCommandSource s, String text) {
        s.sendFeedback(Text.literal("[Horek] " + text));
        return 1;
    }

    private static int add(FabricClientCommandSource s, String name, double x, double y, double z) {
        try {
            var point = new Gps.Point(name, world(), x, y, z, Horek.accent(0));
            gps.add(point);
            gps.select(gps.points().get(gps.points().size() - 1));
        } catch (IOException e) {
            return say(s, "Не удалось сохранить");
        }
        return say(s, "Метка: " + name);
    }

    public static String world() {
        var w = MinecraftClient.getInstance().world;
        return w == null ? "" : w.getRegistryKey().getValue().toString();
    }

    /** "funtime", "reallyworld" или "" для остальных. */
    public static String server() {
        var entry = MinecraftClient.getInstance().getCurrentServerEntry();
        if (entry == null) return "";
        String a = entry.address.toLowerCase();
        return a.contains("funtime") ? "funtime" : a.contains("reallyworld") || a.contains("ruda.me") ? "reallyworld" : "";
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || gps == null) return;
        boolean dead = client.player.isDead();
        if (dead && !wasDead) {
            try {
                for (var p : gps.points()) if (p.name().equals("Смерть")) gps.remove(p);
                gps.add(new Gps.Point("Смерть", world(), client.player.getX(), client.player.getY(),
                    client.player.getZ(), 0xFFFF5566));
            } catch (IOException e) {
                System.err.println("Horek: " + e);
            }
        }
        wasDead = dead;
        var events = Horek.module("events");
        if (!events.enabled || !events.bool("notify").value) return;
        Instant now = Instant.now();
        Duration before = Duration.ofMinutes(events.num("warn").i());
        for (var n : EVENTS.due(server(), now, before))
            client.player.sendMessage(Text.literal("[Horek] Скоро ивент: " + n.name()
                + " через " + Events.format(n.left(now))), false);
    }
}
