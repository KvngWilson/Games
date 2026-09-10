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
        super(numPlayers, initialTime);
        this.byoyomiTime = byoyomiTime;
        this.inByoyomi = new boolean[numPlayers];
    }

    @Override
    protected void updateTime(int playerIndex, long elapsed) {
        playerTimes[playerIndex] -= elapsed;
        
        // Check if entering byoyomi
        if (playerTimes[playerIndex] <= 0 && byoyomiTime > 0) {
            inByoyomi[playerIndex] = true;
            playerTimes[playerIndex] = byoyomiTime;
        } else if (playerTimes[playerIndex] < 0) {
            playerTimes[playerIndex] = 0;
        }
    }

    /**
     * Check if player is in byoyomi period
     * @param playerIndex Player index
     * @return true if in byoyomi
     */
    public boolean isInByoyomi(int playerIndex) {
        return inByoyomi[playerIndex];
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
