package Chess;

import java.util.ArrayList;
import java.util.List;

/**
 * Maintains a complete history of moves made during a game
 */
final class MoveHistory {
    private final List<Move> moves;

    public MoveHistory() {
        this.moves = new ArrayList<>();
    }

    /**
     * Add a move to the history
     */
    public void addMove(Move move) {
        moves.add(move);
    }

    /**
     * Get all moves
     */
    public List<Move> getAllMoves() {
        return new ArrayList<>(moves);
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
            pgn.append(moves.get(i).getNotation()).append(" ");

        }
        return pgn.toString().trim();
    }

}
