package th.park.graves.logic;

/** Grave timer arithmetic: remaining time only goes down while the server runs. */
public final class Clock {
    private Clock() {}

    public static long tick(long remainingMs, long elapsedMs) { return Math.max(0, remainingMs - elapsedMs); }

    /** "mm:ss", rounding a part second up so 0.4 s left still reads 00:01. */
    public static String mmss(long ms) {
        long s = ms <= 0 ? 0 : (ms + 999) / 1000;
        return String.format(java.util.Locale.ROOT, "%02d:%02d", s / 60, s % 60);
    }

    /** True when the time left went from above {@code mark} to at or below it during this tick. */
    public static boolean crossed(long before, long after, long mark) { return before > mark && after <= mark; }
}
