package Shogi;

import java.util.ArrayList;
import java.util.List;

/**
 * Records the complete move history of a Shogi game.
 * Supports KIFU notation export.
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
     * Get total number of moves
     */
    public int getTotalMoves() {
        return moves.size();
    }
    
    /**
     * Generate KIFU notation (Japanese chess notation)
     * Format: Move# Player Move
     * Example:
     * 1. ☗ 7六歩
     * 2. ☖ 3四歩
     */
    public String getKIFUNotation() {
        if (moves.isEmpty()) {
            return "";
        }
        
        StringBuilder kifu = new StringBuilder();
        
        for (int i = 0; i < moves.size(); i++) {
            int moveNum = (i / 2) + 1;
            boolean isSente = (i % 2 == 0);
            Move move = moves.get(i);
            
            // Start new line for each pair of moves
            if (i % 2 == 0) {
                if (i > 0) {
                    kifu.append("\n");
                }
                kifu.append(String.format("%2d. ", moveNum));
            }
            
            // Add player symbol
            kifu.append(isSente ? "☗ " : "☖ ");
            
            // Add move notation
            kifu.append(move.getNotation());
            
            // Add spacing between moves in same line
            if (i % 2 == 0 && i < moves.size() - 1) {
                kifu.append("  ");
            }
        }
        
        return kifu.toString();
    }
    
    /**
     * Get statistics about the game
     */
    public String getStatistics() {
        int senteCaptures = 0;
        int goteCaptures = 0;
        int senteDrops = 0;
        int goteDrops = 0;
        int promotions = 0;
        
        for (int i = 0; i < moves.size(); i++) {
            Move move = moves.get(i);
            boolean isSente = (i % 2 == 0);
            
            if (move.isCapture()) {
                if (isSente) senteCaptures++;
                else goteCaptures++;
            }
            
            if (move.isDrop()) {
                if (isSente) senteDrops++;
                else goteDrops++;
            }
            
            if (move.wasPromoted()) {
                promotions++;
            }
        }
        
        return String.format(
            "Game Statistics:\n" +
            "Total Moves: %d\n" +
            "Sente Captures: %d\n" +
            "Gote Captures: %d\n" +
            "Sente Drops: %d\n" +
            "Gote Drops: %d\n" +
            "Promotions: %d",
            moves.size(),
            senteCaptures,
            goteCaptures,
            senteDrops,
            goteDrops,
            promotions
        );
    }
}
