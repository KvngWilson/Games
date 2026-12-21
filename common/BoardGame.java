package common;

/**
 * Abstract base class for board games
 * Provides common interface and functionality
 */
public abstract class BoardGame {
    protected boolean gameOver;
    protected int moveCount;

    public BoardGame() {
        this.gameOver = false;
        this.moveCount = 0;
    }

    /**
     * Start the game
     */
    public abstract void start();

    /**
     * Check if the game is over
     */
    public boolean isGameOver() {
        return gameOver;
    }

    /**
     * Get the total number of moves made
     */
    public int getMoveCount() {
        return moveCount;
    }

    /**
     * Get game state as a string (FEN, SFEN, SGF, etc.)
     */
    public abstract String getGameState();

    /**
     * Reset the game to initial state
     */
    public abstract void reset();
}
