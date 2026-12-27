package dev.horek.client.gui;

import dev.horek.core.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** 2D-примитивы поверх DrawContext: без своих шейдеров и текстур. */
public final class Draw {
    private Draw() {}

    public static void rounded(DrawContext c, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * (double) r - d * d));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    /** Горизонтальный градиент полосами по 2 пикселя. */
    public static void gradient(DrawContext c, int x, int y, int w, int h, int left, int right) {
        for (int i = 0; i < w; i += 2) {
            c.fill(x + i, y, x + Math.min(w, i + 2), y + h, ColorUtil.lerp(left, right, i / (float) Math.max(1, w - 1)));
        }
    }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        // почти прозрачный текст не рисуем
        if ((color >>> 24) < 8) return;
        c.drawText(MinecraftClient.getInstance().textRenderer, s, x, y, color, true);
    }

    public static int width(String s) {
        return MinecraftClient.getInstance().textRenderer.getWidth(s);
    }

    /** Пиксельная иконка из строк, '#' - закрашенный пиксель. */
    public static void icon(DrawContext c, String[] rows, int x, int y, int color) {
        for (int j = 0; j < rows.length; j++) {
            for (int i = 0; i < rows[j].length(); i++) {
                if (rows[j].charAt(i) == '#') c.fill(x + i, y + j, x + i + 1, y + j + 1, color);
            }
        }
    }
}
