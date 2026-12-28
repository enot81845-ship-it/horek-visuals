package dev.horek.client.gui;

import net.minecraft.client.gui.DrawContext;

/** Маскот: хорёк в новогодней шапке, пиксельный рисунок 16x16. */
public final class Mascot {
    private Mascot() {}

    private static final String[] ROWS = {
        "..........ww....",
        ".......rrrww....",
        "......rrrrr.....",
        ".....rrrrrrr....",
        "..dd.WWWWWWW.dd.",
        ".dppdcccccccdppd",
        ".ddccccccccccdd.",
        "..cddddccddddc..",
        ".cddkwddddkwddc.",
        ".cdddddwwdddddc.",
        ".ccddwwwwwwddcc.",
        ".cccwwwnnwwwccc.",
        "..ccwwwnnwwwcc..",
        "...cwwkwwkwwc...",
        "....ccwwwwcc....",
        ".....ddddddd...."
    };

    private static int color(char ch) {
        return switch (ch) {
            case 'd' -> 0xFF4A2F24;
            case 'c' -> 0xFFF0DFC0;
            case 'w' -> 0xFFFFFFFF;
            case 'p' -> 0xFFF29BA6;
            case 'k' -> 0xFF15100E;
            case 'n' -> 0xFFFF7F93;
            case 'r' -> 0xFFD93843;
            case 'W' -> 0xFFF4F6FA;
            default -> 0;
        };
    }

    public static void draw(DrawContext c, int x, int y, int scale) {
        for (int r = 0; r < ROWS.length; r++)
            for (int i = 0; i < ROWS[r].length(); i++) {
                int color = color(ROWS[r].charAt(i));
                if (color != 0) c.fill(x + i * scale, y + r * scale, x + (i + 1) * scale, y + (r + 1) * scale, color);
            }
    }
}
