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
        super(numPlayers, initialTime);
        this.increment = increment;
    }

    @Override
    protected void updateTime(int playerIndex, long elapsed) {
        playerTimes[playerIndex] -= elapsed;
        playerTimes[playerIndex] += increment; // Add increment
        
        // Ensure time doesn't go negative
        if (playerTimes[playerIndex] < 0) {
            playerTimes[playerIndex] = 0;
        }
    }

    public long getIncrement() {
        return increment;
    }
}
