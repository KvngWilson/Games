package common;

/**
 * Abstract timer for managing game time controls
 * Supports various time control systems (Fischer, Byoyomi, Bronstein, etc.)
 */
public abstract class Timer {
    protected long[] playerTimes;
    protected int activePlayerIndex;
    protected long startTime;
    protected boolean isRunning;
    protected final int numPlayers;
    private final java.util.function.LongSupplier clock;

    /**
     * Create a timer for specified number of players
     * @param numPlayers Number of players (typically 2)
     * @param initialTime Initial time per player in milliseconds
     */
    public Timer(int numPlayers, long initialTime) {
        this(numPlayers, initialTime, System::nanoTime);
    }

    protected Timer(int numPlayers, long initialTime, java.util.function.LongSupplier clock) {
        if (numPlayers < 1 || initialTime < 0) throw new IllegalArgumentException("Invalid clock configuration");
        this.clock = java.util.Objects.requireNonNull(clock);
        this.numPlayers = numPlayers;
        this.playerTimes = new long[numPlayers];
        for (int i = 0; i < numPlayers; i++) {
            playerTimes[i] = initialTime;
        }
        this.activePlayerIndex = -1;
        this.isRunning = false;
    }

    /**
     * Start timer for specified player
     * @param playerIndex Player index (0-based)
     */
    public void start(int playerIndex) {
        if (playerIndex < 0 || playerIndex >= numPlayers) {
            throw new IllegalArgumentException("Invalid player index: " + playerIndex);
        }
        
        if (isRunning && activePlayerIndex == playerIndex) return;
        if (isRunning && activePlayerIndex != -1) {
            stop();
        }
        
        if (isTimeExpired(playerIndex)) return;
        activePlayerIndex = playerIndex;
        startTime = clock.getAsLong();
        isRunning = true;
    }

    /**
     * Stop the active timer
     */
    public void stop() {
        if (!isRunning || activePlayerIndex == -1) {
            return;
        }
        
        long elapsed = elapsedMillis();
        updateTime(activePlayerIndex, elapsed);
        
        isRunning = false;
        activePlayerIndex = -1;
    }

    /**
     * Update player's time after elapsed period
     * @param playerIndex Player to update
     * @param elapsed Elapsed time in milliseconds
     */
    protected long elapsedMillis() { return Math.max(0, (clock.getAsLong() - startTime) / 1_000_000); }

    protected abstract void updateTime(int playerIndex, long elapsed);

    /**
     * Get remaining time for player
     * @param playerIndex Player index
     * @return Remaining time in milliseconds
     */
    public long getRemainingTime(int playerIndex) {
        if (playerIndex < 0 || playerIndex >= numPlayers) {
            return 0;
        }
        
        if (isRunning && activePlayerIndex == playerIndex) {
            long elapsed = elapsedMillis();
            return Math.max(0, playerTimes[playerIndex] - elapsed);
        }
        
        return Math.max(0, playerTimes[playerIndex]);
    }

    /**
     * Check if time has expired for player
     * @param playerIndex Player index
     * @return true if time expired
     */
    public boolean isTimeExpired(int playerIndex) {
        return getRemainingTime(playerIndex) <= 0;
    }

    /**
     * Get formatted time string (MM:SS)
     * @param playerIndex Player index
     * @return Formatted time
     */
    public String getFormattedTime(int playerIndex) {
        long timeMs = getRemainingTime(playerIndex);
        long seconds = (timeMs / 1000) % 60;
        long minutes = (timeMs / 1000) / 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    /**
     * Check if timer is currently running
     */
    public boolean isRunning() {
        return isRunning;
    }

    /**
     * Get active player index
     */
    public int getActivePlayer() {
        return activePlayerIndex;
    }
}
