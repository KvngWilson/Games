package Chess;

import common.MoveClock;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/** Two-player Fischer clock. Only an accepted move earns an increment. */
public final class GameTimer implements MoveClock<Color> {
    private final long[] remaining = new long[Color.values().length];
    private final long increment;
    private final LongSupplier nanoTime;
    private Color active;
    private long started;

    public GameTimer(long initialTimeMs, long incrementMs) {
        this(initialTimeMs, incrementMs, System::nanoTime);
    }

    public GameTimer(long initialTimeMs, long incrementMs, LongSupplier nanoTime) {
        if (initialTimeMs < 0 || incrementMs < 0)
            throw new IllegalArgumentException("Negative clock configuration");
        remaining[Color.WHITE.ordinal()] = remaining[Color.BLACK.ordinal()] = initialTimeMs;
        this.increment = incrementMs;
        this.nanoTime = Objects.requireNonNull(nanoTime);
    }

    @Override
    public void start(Color player) {
        Objects.requireNonNull(player);
        if (active == player)
            return;
        endClock();
        if (expired(player))
            return;
        active = player;
        started = nanoTime.getAsLong();
    }

    private long elapsed() {
        return TimeUnit.NANOSECONDS.toMillis(nanoTime.getAsLong() - started);
    }

    private boolean finish(boolean completedMove) {
        if (active == null)
            return false;
        int index = active.ordinal();
        long time = Math.max(0, remaining[index] - elapsed());
        if (completedMove && time > 0)
            time += Math.min(increment, Long.MAX_VALUE - time);
        remaining[index] = time;
        active = null;
        return time > 0;
    }

    @Override
    public boolean completeMove(Color player) {
        return active != null && active == player && finish(true);
    }

    @Override
    public long getRemainingTime(Color player) {
        long time = remaining[player.ordinal()];
        return active == player ? Math.max(0, time - elapsed()) : time;
    }

    @Override
    public void endClock() {
        finish(false);
    }

    public String getFormattedRemainingTime(Color player) {
        long seconds = getRemainingTime(player) / 1000;
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }
}
