package Shogi;

import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

import common.MoveClock;

/**
 * Two-player main-time clock with a per-move byoyomi period.
 */
public final class GameTimer implements MoveClock<Color> {

    private final long[] mainRemaining = new long[Color.values().length];
    private final boolean[] flagged = new boolean[Color.values().length];
    private final long byoyomi;
    private final LongSupplier nanoTime;
    private Color active;
    private long started;

    public GameTimer(long senteTime, long goteTime, long byoyomi) {
        this(senteTime, goteTime, byoyomi, System::nanoTime);
    }

    public GameTimer(long senteTime, long goteTime, long byoyomi, LongSupplier nanoTime) {
        if (senteTime < 0 || goteTime < 0 || byoyomi < 0
                || Math.max(senteTime, goteTime) > Long.MAX_VALUE - byoyomi) {
            throw new IllegalArgumentException("Invalid time");
        }
        mainRemaining[Color.BLACK.ordinal()] = senteTime;
        mainRemaining[Color.WHITE.ordinal()] = goteTime;
        this.byoyomi = byoyomi;
        this.nanoTime = Objects.requireNonNull(nanoTime);
    }

    @Override
    public void start(Color player) {
        Objects.requireNonNull(player);
        if (active == player) {
            return;
        }
        endClock();
        if (expired(player)) {
            return;
        }
        active = player;
        started = nanoTime.getAsLong();
    }

    private long elapsed() {
        return TimeUnit.NANOSECONDS.toMillis(nanoTime.getAsLong() - started);
    }

    private boolean finish() {
        if (active == null) {
            return false;
        }
        int index = active.ordinal();
        long elapsed = elapsed();
        flagged[index] = elapsed >= mainRemaining[index] + byoyomi;
        mainRemaining[index] = Math.max(0, mainRemaining[index] - elapsed);
        active = null;
        return !flagged[index];
    }

    @Override
    public boolean completeMove(Color player) {
        return active != null && active == player && finish();
    }

    @Override
    public long getRemainingTime(Color player) {
        int index = player.ordinal();
        if (flagged[index]) {
            return 0;
        }
        long time = mainRemaining[index] + byoyomi;
        return active == player ? Math.max(0, time - elapsed()) : time;
    }

    @Override
    public void endClock() {
        finish();
    }
}
