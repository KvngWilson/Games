package Chess;

/**
 * Manages chess game timers for both players in timed games
 */
public class GameTimer implements common.MoveClock<Color> {
    private long whiteTimeMs;
    private long blackTimeMs;
    private long whiteElapsedMs;
    private long blackElapsedMs;
    private long whiteStartTime;
    private long blackStartTime;
    private Color currentPlayer;
    private boolean isRunning;
    private long increment; // Increment per move (in milliseconds)

    /**
     * Create a timer with initial time and optional increment
     * @param initialTimeMs Initial time for each player in milliseconds
     * @param incrementMs Increment per move in milliseconds (0 if no increment)
     */
    public GameTimer(long initialTimeMs, long incrementMs) {
        if (initialTimeMs < 0 || incrementMs < 0) throw new IllegalArgumentException("Negative clock configuration");
        this.whiteTimeMs = initialTimeMs;
        this.blackTimeMs = initialTimeMs;
        this.increment = incrementMs;
        this.whiteElapsedMs = 0;
        this.blackElapsedMs = 0;
        this.currentPlayer = Color.WHITE;
        this.isRunning = false;
    }

    /**
     * Start the timer for a player
     */
    public void start(Color player) {
        if (isRunning && currentPlayer == player) return;
        if (isRunning) stop();
        if (isTimeExpired(player)) return;
        currentPlayer = player;
        if (currentPlayer == Color.WHITE) {
            whiteStartTime = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
        } else {
            blackStartTime = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
        }
        isRunning = true;
    }

    /**
     * Stop the timer and add increment
     */
    public void stop() {
        stop(true);
    }

    private boolean stop(boolean completedMove) {
        if (!isRunning) return false;

        long currentTime = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
        if (currentPlayer == Color.WHITE) {
            whiteElapsedMs += (currentTime - whiteStartTime);
            whiteTimeMs -= (currentTime - whiteStartTime);
            if (completedMove && whiteTimeMs > 0) whiteTimeMs += Math.min(increment, Long.MAX_VALUE - whiteTimeMs);
        } else {
            blackElapsedMs += (currentTime - blackStartTime);
            blackTimeMs -= (currentTime - blackStartTime);
            if (completedMove && blackTimeMs > 0) blackTimeMs += Math.min(increment, Long.MAX_VALUE - blackTimeMs);
        }

        // Ensure time doesn't go negative
        if (whiteTimeMs < 0) whiteTimeMs = 0;
        if (blackTimeMs < 0) blackTimeMs = 0;

        isRunning = false;
        return getRemainingTime(currentPlayer) > 0;
    }

    /** Complete a legal move using one clock sample; no increment on expiry. */
    @Override public void endClock() { pause(); }

    public boolean completeMove(Color player) {
        return isRunning && currentPlayer == player && stop(true);
    }

    /**
     * Get remaining time for a player
     */
    public long getRemainingTime(Color player) {
        if (player == Color.WHITE) {
            if (isRunning && currentPlayer == Color.WHITE) {
                long elapsed = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime()) - whiteStartTime;
                return Math.max(0, whiteTimeMs - elapsed);
            }
            return Math.max(0, whiteTimeMs);
        } else {
            if (isRunning && currentPlayer == Color.BLACK) {
                long elapsed = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime()) - blackStartTime;
                return Math.max(0, blackTimeMs - elapsed);
            }
            return Math.max(0, blackTimeMs);
        }
    }

    /**
     * Check if a player has run out of time
     */
    public boolean isTimeExpired(Color player) {
        return getRemainingTime(player) <= 0;
    }

    /**
     * Get total elapsed time for a player
     */
    public long getElapsedTime(Color player) {
        if (player == Color.WHITE) {
            return whiteElapsedMs;
        } else {
            return blackElapsedMs;
        }
    }

    /**
     * Format time as MM:SS
     */
    public static String formatTime(long milliseconds) {
        long totalSeconds = milliseconds / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    /**
     * Get formatted remaining time
     */
    public String getFormattedRemainingTime(Color player) {
        return formatTime(getRemainingTime(player));
    }

    /**
     * Check if timer is running
     */
    public boolean isRunning() {
        return isRunning;
    }

    /**
     * Pause the timer without switching players
     */
    public void pause() {
        if (isRunning) {
            stop(false);
        }
    }

    /**
     * Resume the timer for the current player
     */
    public void resume() {
        if (!isRunning) {
            start(currentPlayer);
        }
    }

    /**
     * Reset the timer
     */
    public void reset(long initialTimeMs) {
        if (initialTimeMs < 0) throw new IllegalArgumentException("Negative time");
        stop(false);
        this.whiteTimeMs = initialTimeMs;
        this.blackTimeMs = initialTimeMs;
        this.whiteElapsedMs = 0;
        this.blackElapsedMs = 0;
        this.isRunning = false;
    }

    /**
     * Get current player
     */
    public Color getCurrentPlayer() {
        return currentPlayer;
    }

    /**
     * Get increment time
     */
    public long getIncrement() {
        return increment;
    }
}
