package dev.horek.client.gui;

import net.minecraft.client.gui.DrawContext;

import java.time.Duration;
import java.time.LocalDateTime;

/** Снег, гирлянда и отсчёт до Нового года. Позиции считаются из времени, без объектов. */
public final class Snow {
    private Snow() {}

    private static final int[] LIGHTS = {0xFFFF5566, 0xFFFFD166, 0xFF66FF99, 0xFF66CCFF};
    private static final LocalDateTime NEW_YEAR = LocalDateTime.of(2027, 1, 1, 0, 0);

    public static void render(DrawContext c, int w, int h, int flakes) {
        long t = System.currentTimeMillis();
        for (int i = 0; i < flakes; i++) {
            int y = (int) ((t * (20 + i % 30) / 1000 + i * 53L) % h);
            int x = Math.floorMod(i * 97 + (int) (Math.sin(t / 900.0 + i) * 8), w);
            int s = 1 + i % 2;
            c.fill(x, y, x + s, y + s, 0xC0FFFFFF);
        }
        for (int x = 6, i = 0; x < w; x += 14, i++) {
            int color = LIGHTS[(int) ((i + t / 500) % LIGHTS.length)];
            c.fill(x, 2 + i % 2 * 2, x + 3, 5 + i % 2 * 2, color);
        }
        Duration d = Duration.between(LocalDateTime.now(), NEW_YEAR);
        String text = d.isNegative() ? "С Новым 2027 годом!" : String.format("До Нового года: %d д %02d:%02d:%02d",
            d.toDays(), d.toHoursPart(), d.toMinutesPart(), d.toSecondsPart());
        Draw.text(c, text, (w - Draw.width(text)) / 2, h - 12, 0xFFFFE08A);
    }
}
