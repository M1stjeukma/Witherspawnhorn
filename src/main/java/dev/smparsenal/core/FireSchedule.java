package dev.smparsenal.core;

/**
 * Tick-based sequential firing. Item k (0-based) is due at startTick + k*interval in GAME ticks, so server lag can
 * only delay real time, never change the tick spacing. If a tick is ever skipped the missed items are released
 * together on the next poll (never lost).
 */
public final class FireSchedule {
    private final long startTick;
    private final int interval, total;
    private int fired;

    public FireSchedule(long startTick, int interval, int total) {
        if (interval < 1) throw new IllegalArgumentException("interval must be >= 1 tick");
        this.startTick = startTick; this.interval = interval; this.total = total;
    }

    /** @return how many items are due at {@code nowTick} (and marks them fired). */
    public int poll(long nowTick) {
        int due = 0;
        while (fired < total && nowTick >= startTick + (long) fired * interval) { fired++; due++; }
        return due;
    }

    public boolean done() { return fired >= total; }
    public int fired() { return fired; }
}
