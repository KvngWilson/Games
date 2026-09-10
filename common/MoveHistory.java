package common;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Generic move history tracker
 * Can be extended for specific notation systems (PGN, KIFU, SGF, etc.)
 */
public abstract class MoveHistory implements Serializable {
    private static final long serialVersionUID = 1L;

    protected final List<String> moves;
    protected int currentMoveIndex;

    public MoveHistory() {
        this.moves = new ArrayList<>();
        this.currentMoveIndex = -1;
    }

    /**
     * Add a move to history
     */
    public void addMove(String move) {
        // If we're not at the end, truncate history
        if (currentMoveIndex < moves.size() - 1) {
            moves.subList(currentMoveIndex + 1, moves.size()).clear();
        }
        moves.add(move);
        currentMoveIndex++;
    }

    /**
     * Get all moves
     */
    public List<String> getAllMoves() {
        return new ArrayList<>(moves);
    }

    /**
     * Get total number of moves
     */
    public int getTotalMoves() {
        return moves.size();
    }

    /**
     * Get current move index
     */
    public int getCurrentMoveIndex() {
        return currentMoveIndex;
    }

    /**
     * Navigate to specific move
     */
    public boolean goToMove(int index) {
        if (index >= 0 && index < moves.size()) {
            currentMoveIndex = index;
            return true;
        }
        return false;
    }

    /**
     * Go to next move
     */
    public boolean goForward() {
        if (currentMoveIndex < moves.size() - 1) {
            currentMoveIndex++;
            return true;
        }
        return false;
    }

    /**
     * Go to previous move
     */
    public boolean goBack() {
        if (currentMoveIndex > 0) {
            currentMoveIndex--;
            return true;
        }
        return false;
    }

    /**
     * Clear all history
     */
    public void clear() {
        moves.clear();
        currentMoveIndex = -1;
    }

    /**
     * Export to game-specific notation
     */
    public abstract String export();

    /**
     * Get last move
     */
    public String getLastMove() {
        if (moves.isEmpty()) {
            return null;
        }
        return moves.get(moves.size() - 1);
    }
}
