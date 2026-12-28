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

    private static final java.util.Set<String> FRIENDS = new java.util.HashSet<>();

    public static boolean hasMascot(String name) {
        var self = MinecraftClient.getInstance().player;
        return FRIENDS.contains(name.toLowerCase()) || self != null && self.getName().getString().equals(name);
    }

    private static void loadFriends() throws IOException {
        Path f = DIR.resolve("friends.txt");
        if (!Files.exists(f)) Files.writeString(f, "");
        FRIENDS.clear();
        for (String s : Files.readAllLines(f)) if (!s.isBlank()) FRIENDS.add(s.strip().toLowerCase());
    }

    public static void init() {
        // клик по строке с координатами ивента ведёт GPS к ним
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (overlay || server().isEmpty() || !Horek.module("gps").enabled) return message;
            var pos = dev.horek.events.Coords.parse(message.getString());
            if (pos == null) return message;
            var click = new net.minecraft.text.ClickEvent.RunCommand("/horek event " + pos.x() + " " + pos.z());
            return Text.empty().styled(s -> s.withClickEvent(click))
                .append(message)
                .append(Text.literal(" [➤ Вести]").styled(s -> s.withColor(0xFFC85A).withBold(true)));
        });
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || server().isEmpty() || !Horek.module("gps").enabled
                    || !Horek.module("gps").bool("auto").value) return;
            var pos = dev.horek.events.Coords.parse(message.getString());
            if (pos != null) toEvent(pos);
        });
        try {
            Files.createDirectories(DIR);
            if (!Files.exists(SCHEDULE)) Files.writeString(SCHEDULE,
                "# сервер;название;когда (время московское)\n# funtime;Название;18:00\n# reallyworld;Название;2026-12-31T20:00\n");
            EVENTS.load(SCHEDULE);
            loadFriends();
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
            .then(literal("event")
                .then(argument("x", com.mojang.brigadier.arguments.IntegerArgumentType.integer())
                .then(argument("z", com.mojang.brigadier.arguments.IntegerArgumentType.integer()).executes(c -> {
                    toEvent(new dev.horek.events.Coords.Pos(
                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "x"), -1000,
                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "z")));
                    return say(c.getSource(), "Веду к ивенту");
                }))))
            .then(literal("off").executes(c -> { gps.select(null); return 1; }))
            .then(literal("reload").executes(c -> {
                try {
                    EVENTS.load(SCHEDULE);
                    loadFriends();
                } catch (IOException e) {
                    return say(c.getSource(), "Не удалось прочитать events.txt");
                }
                return say(c.getSource(), "Расписание загружено, ошибок: " + EVENTS.errors().size());
            }))));
    }

    private static void toEvent(dev.horek.events.Coords.Pos pos) {
        var player = MinecraftClient.getInstance().player;
        if (gps == null || player == null) return;
        double y = pos.y() == -1000 ? player.getY() : pos.y();
        gps.select(new Gps.Point("Ивент", world(), pos.x(), y, pos.z(), 0xFFFFC85A));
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
