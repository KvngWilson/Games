package Chess;

/**
 * Manages chess game timers for both players in timed games
 */
public class GameTimer {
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
        currentPlayer = player;
        if (currentPlayer == Color.WHITE) {
            whiteStartTime = System.currentTimeMillis();
        } else {
            blackStartTime = System.currentTimeMillis();
        }
        isRunning = true;
    }

    /**
     * Stop the timer and add increment
     */
    public void stop() {
        if (!isRunning) {
            return;
        }

        long currentTime = System.currentTimeMillis();
        if (currentPlayer == Color.WHITE) {
            whiteElapsedMs += (currentTime - whiteStartTime);
            whiteTimeMs -= (currentTime - whiteStartTime);
            whiteTimeMs += increment; // Add increment
        } else {
            blackElapsedMs += (currentTime - blackStartTime);
            blackTimeMs -= (currentTime - blackStartTime);
            blackTimeMs += increment; // Add increment
        }

        // Ensure time doesn't go negative
        if (whiteTimeMs < 0) whiteTimeMs = 0;
        if (blackTimeMs < 0) blackTimeMs = 0;

        isRunning = false;
    }

    /**
     * Get remaining time for a player
     */
    public long getRemainingTime(Color player) {
        if (player == Color.WHITE) {
            if (isRunning && currentPlayer == Color.WHITE) {
                long elapsed = System.currentTimeMillis() - whiteStartTime;
                return Math.max(0, whiteTimeMs - elapsed);
            }
            return Math.max(0, whiteTimeMs);
        } else {
            if (isRunning && currentPlayer == Color.BLACK) {
                long elapsed = System.currentTimeMillis() - blackStartTime;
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
            stop();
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
        stop();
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
