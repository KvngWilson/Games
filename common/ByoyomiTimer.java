package common;

/**
 * Byoyomi time control implementation (Japanese time system)
 * Used in Shogi and Go
 */
public class ByoyomiTimer extends Timer {
    private final long byoyomiTime;
    private final boolean[] inByoyomi;

    /**
     * Create a Byoyomi timer
     * @param numPlayers Number of players
     * @param initialTime Main time per player
     * @param byoyomiTime Time per move in byoyomi period (milliseconds)
     */
    public ByoyomiTimer(int numPlayers, long initialTime, long byoyomiTime) {
        this(numPlayers, initialTime, byoyomiTime, System::nanoTime);
    }

    public ByoyomiTimer(int numPlayers, long initialTime, long byoyomiTime, java.util.function.LongSupplier clock) {
        super(numPlayers, initialTime, clock);
        if (byoyomiTime < 0 || initialTime > Long.MAX_VALUE - byoyomiTime) throw new IllegalArgumentException("Invalid byoyomi");
        this.byoyomiTime = byoyomiTime;
        this.inByoyomi = new boolean[numPlayers];
        if (initialTime == 0 && byoyomiTime > 0) {
            java.util.Arrays.fill(inByoyomi, true);
            java.util.Arrays.fill(playerTimes, byoyomiTime);
        }
    }

    @Override
    protected void updateTime(int playerIndex, long elapsed) {
        long allowance = allowance(playerIndex);
        if (elapsed >= allowance) { playerTimes[playerIndex] = 0; inByoyomi[playerIndex] = true; }
        else if (inByoyomi[playerIndex] || elapsed >= playerTimes[playerIndex]) {
            inByoyomi[playerIndex] = true; playerTimes[playerIndex] = byoyomiTime;
        } else playerTimes[playerIndex] -= elapsed;
    }

    private long allowance(int i) { return playerTimes[i] + (inByoyomi[i] ? 0 : byoyomiTime); }

    @Override public long getRemainingTime(int i) {
        if (i < 0 || i >= numPlayers) return 0;
        return Math.max(0, allowance(i) - (isRunning && activePlayerIndex == i ? elapsedMillis() : 0));
    }

    /**
     * Check if player is in byoyomi period
     * @param playerIndex Player index
     * @return true if in byoyomi
     */
    public boolean isInByoyomi(int playerIndex) {
        return byoyomiTime > 0 && (inByoyomi[playerIndex] || (isRunning && activePlayerIndex == playerIndex && elapsedMillis() >= playerTimes[playerIndex]));
    }

    public long getByoyomiTime() {
        return byoyomiTime;
    }

    @Override
    public String getFormattedTime(int playerIndex) {
        if (isInByoyomi(playerIndex)) {
            long timeMs = getRemainingTime(playerIndex);
            return String.format("Byoyomi: %d sec", timeMs / 1000);
        }
        return super.getFormattedTime(playerIndex);
    }
}
