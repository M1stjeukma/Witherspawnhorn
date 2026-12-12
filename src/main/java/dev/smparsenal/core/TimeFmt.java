package dev.smparsenal.core;

public final class TimeFmt {
    private TimeFmt() {}

    /** "3m 00s" / "45s" from server ticks (rounded up so 1 tick left shows 1s). */
    public static String ticks(long ticks) {
        long s = Math.max(0, (ticks + 19) / 20);
        return s >= 60 ? (s / 60) + "m " + String.format("%02d", s % 60) + "s" : s + "s";
    }
}
