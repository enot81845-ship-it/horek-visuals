package dev.horek.gps;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Метки и навигация. Не зависит от API Minecraft. */
public final class Gps {
    public record Point(String name, String world, double x, double y, double z, int color) {}

    private final List<Point> points = new ArrayList<>();
    private final Path file;
    private Point target;

    public Gps(Path file) throws IOException {
        this.file = file;
        if (!Files.exists(file)) return;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String[] p = line.split("\t");
            if (p.length != 6) continue;
            try {
                points.add(new Point(p[0], p[1], Double.parseDouble(p[2]), Double.parseDouble(p[3]),
                        Double.parseDouble(p[4]), Integer.parseUnsignedInt(p[5], 16)));
            } catch (NumberFormatException ignored) { } // битая строка пропускается
        }
    }

    public List<Point> points() { return List.copyOf(points); }
    public Point target() { return target; }
    public void select(Point p) { target = p; }

    public void add(Point p) throws IOException {
        points.add(new Point(p.name().replaceAll("[\t\r\n]", " "), p.world(), p.x(), p.y(), p.z(), p.color()));
        save();
    }

    public void remove(Point p) throws IOException {
        points.remove(p);
        if (p.equals(target)) target = null;
        save();
    }

    private void save() throws IOException {
        List<String> out = new ArrayList<>();
        for (Point p : points)
            out.add(String.join("\t", p.name(), p.world(), "" + p.x(), "" + p.y(), "" + p.z(),
                    Integer.toHexString(p.color())));
        Files.write(file, out, StandardCharsets.UTF_8);
    }

    public static double distance(Point p, double x, double z) {
        return Math.hypot(p.x() - x, p.z() - z);
    }

    /** Угол стрелки: 0 = вперёд, положительный = вправо. yaw как в Minecraft (0 = юг). */
    public static float arrow(Point p, double x, double z, float yaw) {
        double want = Math.toDegrees(Math.atan2(-(p.x() - x), p.z() - z));
        double d = ((want - yaw) % 360 + 540) % 360 - 180;
        return (float) d;
    }

    public static String heading(float yaw) {
        String[] n = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        return n[Math.floorMod(Math.round(yaw / 45f), 8)];
    }
}
