package dev.horek.core;

import java.util.ArrayDeque;

/** Клики за последнюю секунду. */
public final class ClickCounter {
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean wasDown;

    public void sample(boolean down, long now) {
        if (down && !wasDown) clicks.add(now);
        wasDown = down;
    }

    public int cps(long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() >= 1000) clicks.removeFirst();
        return clicks.size();
    }
}
