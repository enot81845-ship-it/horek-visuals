package dev.horek.core;

public final class ColorUtil {
    private ColorUtil() {}

    public static int withAlpha(int argb, float mul) {
        int a = Math.round((argb >>> 24) * Math.max(0, Math.min(1, mul)));
        return (argb & 0xFFFFFF) | (a << 24);
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int x = (a >>> shift) & 255, y = (b >>> shift) & 255;
            out |= Math.round(x + (y - x) * t) << shift;
        }
        return out;
    }

    /** h, s, v в диапазоне 0..1. */
    public static int hsv(float h, float s, float v, int alpha) {
        float x = (h - (float) Math.floor(h)) * 6;
        int i = (int) x;
        float f = x - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (alpha << 24) | (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    public static float[] toHsv(int argb) {
        float r = ((argb >> 16) & 255) / 255f, g = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        float h = 0;
        if (d > 0) {
            if (max == r) h = ((g - b) / d) / 6f;
            else if (max == g) h = ((b - r) / d + 2) / 6f;
            else h = ((r - g) / d + 4) / 6f;
            if (h < 0) h += 1;
        }
        return new float[] {h, max == 0 ? 0 : d / max, max};
    }

    public static int rainbow(long timeMs, float offset, int alpha) {
        return hsv((timeMs % 4000) / 4000f + offset, 0.6f, 1f, alpha);
    }
}
