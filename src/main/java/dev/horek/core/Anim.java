package dev.horek.core;

/** Плавное значение, не зависящее от FPS. */
public final class Anim {
    private float value;
    private long last = -1;

    public Anim(float start) { value = start; }

    public float update(float target, float speed, long nowMs) {
        float dt = last < 0 ? 0 : Math.min(0.1f, Math.max(0, (nowMs - last) / 1000f));
        last = nowMs;
        value += (target - value) * (1 - (float) Math.exp(-speed * dt));
        if (Math.abs(target - value) < 0.001f) value = target;
        return value;
    }

    public float get() { return value; }

    public static float easeOut(float t) {
        float u = 1 - Math.max(0, Math.min(1, t));
        return 1 - u * u * u;
    }
}
