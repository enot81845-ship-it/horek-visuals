package dev.horek.events;

import java.util.Locale;
import java.util.regex.Pattern;

/** Достаёт координаты ивента из строки чата. Высота -1000 = не указана. */
public final class Coords {
    public record Pos(int x, int y, int z) {}

    private static final Pattern EVENT = Pattern.compile(
        "ивент|аирдроп|эйрдроп|сундук|маяк|алтар|метеорит|вулкан|корабл|груз|мистическ");
    private static final Pattern LABEL = Pattern.compile("(?<![\\p{L}])[xyzх]\\s*[:=]?\\s*(?=-?\\d)");
    private static final Pattern NUMBERS = Pattern.compile(
        "(?<![\\d:.])(-?\\d{1,6})(?:\\s*[,;/]\\s*|\\s+)(-?\\d{1,6})(?:(?:\\s*[,;/]\\s*|\\s+)(-?\\d{1,6}))?(?![\\d:.]\\d)");

    public static Pos parse(String message) {
        String s = message.toLowerCase(Locale.ROOT).replaceAll("§.", "");
        if (!EVENT.matcher(s).find()) return null;
        boolean labelled = s.contains("коорд");
        var m = NUMBERS.matcher(LABEL.matcher(s).replaceAll(""));
        while (m.find()) {
            int a = Integer.parseInt(m.group(1)), b = Integer.parseInt(m.group(2));
            if (m.group(3) != null) return new Pos(a, b, Integer.parseInt(m.group(3)));
            if (labelled) return new Pos(a, -1000, b);
        }
        return null;
    }
}
