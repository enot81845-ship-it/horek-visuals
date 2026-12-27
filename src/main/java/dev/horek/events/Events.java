package dev.horek.events;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/**
 * Расписание из файла. Строка: сервер;название;когда
 * когда = "18:00" (ежедневно) или "2026-12-31T20:00" (один раз).
 */
public final class Events {
    public record Next(String server, String name, Instant start) {
        public Duration left(Instant now) { return Duration.between(now, start); }
    }

    private record Rule(String server, String name, LocalTime daily, LocalDateTime once) {}

    private final List<Rule> rules = new ArrayList<>();
    private final Set<Next> notified = new HashSet<>();
    private final List<String> errors = new ArrayList<>();
    private final ZoneId zone;

    public Events(ZoneId zone) { this.zone = zone; }

    public List<String> errors() { return List.copyOf(errors); }

    public void load(Path file) throws IOException {
        rules.clear();
        errors.clear();
        if (!Files.exists(file)) return;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            line = line.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] p = line.split(";");
            try {
                String when = p[2].strip();
                boolean once = when.contains("T");
                rules.add(new Rule(p[0].strip(), p[1].strip(),
                        once ? null : LocalTime.parse(when), once ? LocalDateTime.parse(when) : null));
            } catch (RuntimeException e) {
                errors.add(line);
            }
        }
    }

    /** Ближайшие ивенты сервера по порядку. */
    public List<Next> upcoming(String server, Instant now) {
        List<Next> out = new ArrayList<>();
        LocalDate today = LocalDate.ofInstant(now, zone);
        for (Rule r : rules) {
            if (!r.server().equalsIgnoreCase(server)) continue;
            LocalDateTime at = r.once() != null ? r.once() : today.atTime(r.daily());
            Instant start = at.atZone(zone).toInstant();
            if (start.isBefore(now)) {
                if (r.once() != null) continue;
                start = at.plusDays(1).atZone(zone).toInstant();
            }
            out.add(new Next(r.server(), r.name(), start));
        }
        out.sort(Comparator.comparing(Next::start));
        return out;
    }

    /** Ивенты, о которых пора предупредить; каждый запуск возвращается один раз. */
    public List<Next> due(String server, Instant now, Duration before) {
        List<Next> out = new ArrayList<>();
        for (Next n : upcoming(server, now))
            if (n.left(now).compareTo(before) <= 0 && notified.add(n)) out.add(n);
        return out;
    }

    public static String format(Duration d) {
        long s = Math.max(0, d.toSeconds());
        return s >= 3600 ? String.format("%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : String.format("%02d:%02d", s / 60, s % 60);
    }
}
