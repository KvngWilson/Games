package common;

/**
 * Fischer time control implementation (increment per move)
 * Used in Chess
 */
public class FischerTimer extends Timer {
    private final long increment;

    /**
     * Create a Fischer timer with increment
     * @param numPlayers Number of players
     * @param initialTime Initial time per player
     * @param increment Time increment per move in milliseconds
     */
    public FischerTimer(int numPlayers, long initialTime, long increment) {
        this(numPlayers, initialTime, increment, System::nanoTime);
    }

    public FischerTimer(int numPlayers, long initialTime, long increment, java.util.function.LongSupplier clock) {
        super(numPlayers, initialTime, clock);
        if (increment < 0) throw new IllegalArgumentException("Negative increment");
        this.increment = increment;
    }

    @Override
    protected void updateTime(int playerIndex, long elapsed) {
        long remaining = playerTimes[playerIndex] - elapsed;
        playerTimes[playerIndex] = remaining <= 0 ? 0 : remaining + Math.min(increment, Long.MAX_VALUE - remaining);
    }

    public long getIncrement() {
        return increment;
    }
}
