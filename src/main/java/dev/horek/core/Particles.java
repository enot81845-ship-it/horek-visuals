package dev.horek.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Физика частиц без зависимости от Minecraft. Количество ограничено ради FPS. */
public final class Particles {
    public static final int LIMIT = 600;

    public static final class P {
        public double x, y, z, vx, vy, vz;
        public final long born, lifeMs;
        public final int color, shape;
        public final float size;

        P(long born, long lifeMs, int color, int shape, float size) {
            this.born = born;
            this.lifeMs = lifeMs;
            this.color = color;
            this.shape = shape;
            this.size = size;
        }
        public float age(long now) { return Math.min(1f, (now - born) / (float) lifeMs); }
    }

    private final List<P> list = new ArrayList<>();
    private final Random random = new Random();
    private long last = -1;

    public List<P> all() { return list; }

    public void clear() {
        list.clear();
        last = -1;
    }

    public void burst(double x, double y, double z, int count, double speed,
                      int color, int shape, float size, long lifeMs, long now) {
        for (int i = 0; i < count; i++) {
            if (list.size() >= LIMIT) list.remove(0);
            P p = new P(now, lifeMs, color, shape, size);
            p.x = x;
            p.y = y;
            p.z = z;
            double yaw = random.nextDouble() * Math.PI * 2;
            double pitch = Math.asin(random.nextDouble() * 2 - 1);
            double s = speed * (0.4 + random.nextDouble() * 0.6);
            p.vx = Math.cos(pitch) * Math.cos(yaw) * s;
            p.vy = Math.sin(pitch) * s + speed * 0.3;
            p.vz = Math.cos(pitch) * Math.sin(yaw) * s;
            list.add(p);
        }
    }

    public void update(long now) {
        double dt = last < 0 ? 0 : Math.min(0.05, Math.max(0, (now - last) / 1000.0));
        last = now;
        double drag = Math.exp(-2.5 * dt);
        for (Iterator<P> it = list.iterator(); it.hasNext();) {
            P p = it.next();
            if (now - p.born >= p.lifeMs) {
                it.remove();
                continue;
            }
            p.vy -= 4.0 * dt;
            p.vx *= drag;
            p.vy *= drag;
            p.vz *= drag;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.z += p.vz * dt;
        }
    }
}
