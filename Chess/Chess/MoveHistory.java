package Chess;

import java.util.ArrayList;
import java.util.List;

/**
 * Maintains a complete history of moves made during a game
 */
public class MoveHistory {
    private List<Move> moves;
    private int moveNumber; // Full move number (incremented after black's move)

    public MoveHistory() {
        this.moves = new ArrayList<>();
        this.moveNumber = 1;
    }

    /**
     * Add a move to the history
     */
    public void addMove(Move move) {
        moves.add(move);
    }

    /**
     * Get a specific move by index
     */
    public Move getMove(int index) {
        if (index >= 0 && index < moves.size()) {
            return moves.get(index);
        }
        return null;
    }

    /**
     * Get the last move made
     */
    public Move getLastMove() {
        if (moves.isEmpty()) {
            return null;
        }
        return moves.get(moves.size() - 1);
    }

    /**
     * Get the move before the last one
     */
    public Move getPreviousMove() {
        if (moves.size() < 2) {
            return null;
        }
        return moves.get(moves.size() - 2);
    }

    /**
     * Get all moves
     */
    public List<Move> getAllMoves() {
        return new ArrayList<>(moves);
    }

    /**
     * Get the number of moves made
     */
    public int getTotalMoves() {
        return moves.size();
    }

    /**
     * Get moves in PGN notation
     */
    public String getPGNNotation() {
        StringBuilder pgn = new StringBuilder();
        for (int i = 0; i < moves.size(); i++) {
            if (i % 2 == 0) {
                pgn.append((i / 2) + 1).append(". ");
            }
            pgn.append(moves.get(i).generateNotation()).append(" ");
            if (i % 2 == 1) {
                pgn.append(" ");
            }
        }
        return pgn.toString().trim();
    }

    /**
     * Get moves since last capture or pawn move (for 50-move rule)
     */
    public List<Move> getMovesWithoutCaptureOrPawnMove() {
        List<Move> recent = new ArrayList<>();
        for (int i = moves.size() - 1; i >= 0; i--) {
            Move move = moves.get(i);
            if (move.isCapture() || isPawnMove(move)) {
                break;
            }
            recent.add(0, move);
        }
        return recent;
    }

    /**
     * Get the number of halfmoves since last capture or pawn move
     */
    public int getHalfmovesSinceCaptureOrPawn() {
        return getMovesWithoutCaptureOrPawnMove().size();
    }

    /**
     * Check if a move is a pawn move
     */
    private boolean isPawnMove(Move move) {
        return move.getMovedPiece().getClass().getSimpleName().equals("Pawn");
    }

    /**
     * Clear the history (for new game)
     */
    public void clear() {
        moves.clear();
        moveNumber = 1;
    }

    /**
     * Undo the last move
     */
    public Move undoLastMove() {
        if (!moves.isEmpty()) {
            return moves.remove(moves.size() - 1);
        }
        return null;
    }

    /**
     * Get move count for halfmove (ply) count
     */
    public int getHalfmoveCount() {
        return moves.size();
    }

    /**
     * Get full move number
     */
    public int getFullMoveNumber() {
        return (moves.size() / 2) + 1;
    }
}
