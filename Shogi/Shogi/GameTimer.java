package Shogi;

import java.io.Serializable;
import java.util.Date;

/**
 * Manages game timing for both players in Shogi.
 * Supports byoyomi (countdown) time control.
 */
public class GameTimer implements Serializable, common.MoveClock<Color> {
    private static final long serialVersionUID = 1L;
    
    private long senteTimeRemaining; // milliseconds
    private long goteTimeRemaining; // milliseconds
    private long byoyomiTime; // milliseconds per move in byoyomi
    private transient long startTime;
    private transient Color activePlayer;
    private transient boolean isRunning;
    private boolean senteExpired, goteExpired;
    
    /**
     * Create timer with initial time for each player
     * @param initialTime Time in milliseconds per player
     */
    public GameTimer(long initialTime) {
        this(initialTime, initialTime, 0);
    }
    
    /**
     * Create timer with initial time and byoyomi
     * @param senteTime Initial time for sente (milliseconds)
     * @param goteTime Initial time for gote (milliseconds)
     * @param byoyomi Byoyomi time per move (milliseconds), 0 for no byoyomi
     */
    public GameTimer(long senteTime, long goteTime, long byoyomi) {
        if (senteTime < 0 || goteTime < 0 || byoyomi < 0 || Math.max(senteTime, goteTime) > Long.MAX_VALUE - byoyomi) throw new IllegalArgumentException("Invalid time");
        this.senteTimeRemaining = senteTime;
        this.goteTimeRemaining = goteTime;
        this.byoyomiTime = byoyomi;
        this.activePlayer = null;
        this.isRunning = false;
    }
    
    /**
     * Start the timer for specified player
     */
    public void start(Color player) {
        if (isRunning && activePlayer == player) return;
        if (isRunning && activePlayer != null) {
            // Stop current player's timer first
            stop();
        }
        
        if (hasTimeExpired(player)) return;
        activePlayer = player;
        startTime = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
        isRunning = true;
    }
    
    /**
     * Stop the current timer
     */
    public void stop() { finish(); }

    @Override public void endClock() { stop(); }

    public boolean completeMove(Color player) {
        return isRunning && activePlayer == player && finish();
    }

    private boolean finish() {
        if (!isRunning || activePlayer == null) return false;
        
        long elapsed = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime()) - startTime;
        
        boolean sente = activePlayer == Color.BLACK;
        long main = sente ? senteTimeRemaining : goteTimeRemaining;
        boolean expired = elapsed >= main + byoyomiTime;
        if (sente) { senteExpired = expired; senteTimeRemaining = Math.max(0, main - elapsed); }
        else { goteExpired = expired; goteTimeRemaining = Math.max(0, main - elapsed); }

        isRunning = false;
        activePlayer = null;
        return !expired;
    }
    
    /**
     * Get remaining time for specified player
     */
    public long getRemainingTime(Color player) {
        if (player == Color.BLACK ? senteExpired : goteExpired) return 0;
        long baseTime = (player == Color.BLACK ? senteTimeRemaining : goteTimeRemaining) + byoyomiTime;
        
        // If this player's timer is running, subtract elapsed time
        if (isRunning && activePlayer == player) {
            long elapsed = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime()) - startTime;
            baseTime -= elapsed;
        }
        
        return Math.max(0, baseTime);
    }
    
    /**
     * Check if player has run out of time
     */
    public boolean hasTimeExpired(Color player) {
        return getRemainingTime(player) <= 0;
    }
    
    /**
     * Get formatted time string (MM:SS)
     */
    public String getFormattedTime(Color player) {
        long time = getRemainingTime(player);
        long seconds = time / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;
        
        if (minutes >= 60) {
            long hours = minutes / 60;
            minutes = minutes % 60;
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        
        return String.format("%d:%02d", minutes, seconds);
    }
    
    /**
     * Reset timer to initial values
     */
    public void reset(long senteTime, long goteTime) {
        if (senteTime < 0 || goteTime < 0 || Math.max(senteTime, goteTime) > Long.MAX_VALUE - byoyomiTime) throw new IllegalArgumentException("Invalid time");
        stop();
        senteExpired = goteExpired = false;
        this.senteTimeRemaining = senteTime;
        this.goteTimeRemaining = goteTime;
    }
    
    /**
     * Check if timer is currently running
     */
    public boolean isRunning() {
        return isRunning;
    }
    
    /**
     * Get the player whose timer is active
     */
    public Color getActivePlayer() {
        return activePlayer;
    }
    
    /**
     * Set byoyomi time
     */
    public void setByoyomiTime(long byoyomi) {
        if (isRunning || byoyomi < 0 || Math.max(senteTimeRemaining, goteTimeRemaining) > Long.MAX_VALUE - byoyomi) throw new IllegalArgumentException("Invalid byoyomi change");
        this.byoyomiTime = byoyomi;
    }
    
    /**
     * Get byoyomi time
     */
    public long getByoyomiTime() {
        return byoyomiTime;
    }
    
    /**
     * Check if in byoyomi period
     */
    public boolean isInByoyomi(Color player) {
        if (byoyomiTime == 0) {
            return false;
        }
        
        long remaining = getRemainingTime(player);
        return remaining <= byoyomiTime;
    }
    
    @Override
    public String toString() {
        return String.format("Sente: %s | Gote: %s", 
            getFormattedTime(Color.BLACK),
            getFormattedTime(Color.WHITE));
    }
}
