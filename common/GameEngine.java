package common;

/**
 * Interface for game engines (Stockfish, Apery, etc.)
 * Provides unified API for different engine protocols
 */
public interface GameEngine {
    /**
     * Initialize the engine
     * @return true if initialization successful
     */
    boolean initialize();

    /**
     * Shutdown the engine and cleanup resources
     */
    void shutdown();

    /**
     * Check if engine is ready
     */
    boolean isReady();

    /**
     * Get the best move for current position
     * @param position Game state in appropriate notation (FEN, SFEN, etc.)
     * @return Best move in standard notation
     */
    String getBestMove(String position);

    /**
     * Get the best move with time constraint
     * @param position Game state
     * @param timeMs Time limit in milliseconds
     * @return Best move
     */
    String getBestMove(String position, long timeMs);

    /**
     * Evaluate a position
     * @param position Game state
     * @return Evaluation in centipawns (positive = good for first player)
     */
    int evaluatePosition(String position);

    /**
     * Get engine name
     */
    String getEngineName();

    /**
     * Set search depth
     * @param depth Search depth in plies
     */
    void setSearchDepth(int depth);

    /**
     * Set hash table size
     * @param sizeMb Hash size in megabytes
     */
    void setHashSize(int sizeMb);

    /**
     * Set number of threads
     * @param threads Thread count
     */
    void setThreads(int threads);
}
