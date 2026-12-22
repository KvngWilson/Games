package Chess;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Detects draw conditions: 50-move rule and threefold repetition
 */
public class DrawChecker {
    private MoveHistory moveHistory;
    private Map<String, Integer> positionCounts; // Tracks position repetitions
    private String currentKey;
    private int halfmovesSinceCaptureOrPawn; // For 50-move rule

    public DrawChecker(MoveHistory moveHistory) {
        this.moveHistory = moveHistory;
        this.positionCounts = new HashMap<>();
        this.halfmovesSinceCaptureOrPawn = 0;
    }

    /**
     * Update the position state after a move
     */
    public void recordInitialPosition(String key) {
        incrementPositionCount(key);
    }

    public void updateAfterMove(Move move, String boardFEN) {
        // Update halfmove counter for 50-move rule
        if (move.isCapture() || isPawnMove(move)) {
            halfmovesSinceCaptureOrPawn = 0;
        } else {
            halfmovesSinceCaptureOrPawn++;
        }

        // Update position count for threefold repetition
        incrementPositionCount(boardFEN);
    }

    /**
     * Check if 50-move rule is satisfied (draw)
     */
    void setInitialHalfmoves(int count) { halfmovesSinceCaptureOrPawn=count; }

    public boolean isFiftyMoveRuleDraw() {
        // 50-move rule = 100 halfmoves
        return halfmovesSinceCaptureOrPawn >= 100;
    }

    /**
     * Check if threefold repetition has occurred (draw)
     */
    public boolean isThreefoldRepetition() {
        return getCurrentPositionCount(currentKey) >= 3;
    }

    /**
     * Check if fivefold repetition has occurred (automatic draw)
     */
    public boolean isFivefoldRepetition() {
        return getCurrentPositionCount(currentKey) >= 5;
    }

    /**
     * Check if game should end in draw
     */
    public boolean isSeventyFiveMoveRuleDraw() { return halfmovesSinceCaptureOrPawn >= 150; }

    public boolean isDrawByRule() {
        return isFiftyMoveRuleDraw() || isThreefoldRepetition();
    }

    /**
     * Get current halfmove count since last capture or pawn move
     */
    public int getHalfmovesSinceCaptureOrPawn() {
        return halfmovesSinceCaptureOrPawn;
    }

    /**
     * Get count of current position
     */
    public int getCurrentPositionCount(String boardFEN) {
        return positionCounts.getOrDefault(boardFEN, 0);
    }

    /**
     * Increment position count
     */
    private void incrementPositionCount(String boardFEN) {
        currentKey = boardFEN;
        positionCounts.put(boardFEN, positionCounts.getOrDefault(boardFEN, 0) + 1);
    }

    /**
     * Reset position counts (for new game)
     */
    public void reset() {
        positionCounts.clear();
        currentKey = null;
        halfmovesSinceCaptureOrPawn = 0;
    }

    /**
     * Check if a move is a pawn move
     */
    private boolean isPawnMove(Move move) {
        return move.getMovedPiece().getClass().getSimpleName().equals("Pawn");
    }

    /**
     * Undo the last move
     */
    public void undoLastMove(Move move, String previousBoardFEN, String currentBoardFEN) {
        currentKey = previousBoardFEN;
        // Decrease position count for current position
        int count = positionCounts.getOrDefault(currentBoardFEN, 1);
        if (count > 1) {
            positionCounts.put(currentBoardFEN, count - 1);
        } else {
            positionCounts.remove(currentBoardFEN);
        }

        // Restore halfmove counter
        if (move.isCapture() || isPawnMove(move)) {
            // Need to recalculate from history
            recalculateHalfmoveCounter();
        } else {
            halfmovesSinceCaptureOrPawn--;
        }
    }

    /**
     * Recalculate halfmove counter from move history
     */
    private void recalculateHalfmoveCounter() {
        List<Move> moves = moveHistory.getMovesWithoutCaptureOrPawnMove();
        halfmovesSinceCaptureOrPawn = moves.size();
    }

    /**
     * Get a string representation of draw conditions
     */
    public String getDrawStatus() {
        StringBuilder sb = new StringBuilder();
        sb.append("50-move rule halfmoves: ").append(halfmovesSinceCaptureOrPawn).append("/100\n");

        // Find position with highest count
        int maxRepetition = 0;
        for (int count : positionCounts.values()) {
            if (count > maxRepetition) {
                maxRepetition = count;
            }
        }
        sb.append("Max position repetition: ").append(maxRepetition).append("/3");

        return sb.toString();
    }
}
