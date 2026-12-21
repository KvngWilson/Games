package Shogi;

import Shogi.pieces.ShogiPiece;
import java.util.ArrayList;
import java.util.List;
import java.io.Serializable;

/**
 * Records the complete move history of a Shogi game.
 * Supports KIFU notation export.
 */
public class MoveHistory implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final List<Move> moves;
    private int moveNumber;
    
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
     * Get all moves
     */
    public List<Move> getAllMoves() {
        return new ArrayList<>(moves);
    }
    
    /**
     * Get last move
     */
    public Move getLastMove() {
        if (moves.isEmpty()) {
            return null;
        }
        return moves.get(moves.size() - 1);
    }
    
    /**
     * Get total number of moves
     */
    public int getTotalMoves() {
        return moves.size();
    }
    
    /**
     * Get move at specific index (0-based)
     */
    public Move getMove(int index) {
        if (index < 0 || index >= moves.size()) {
            return null;
        }
        return moves.get(index);
    }
    
    /**
     * Clear all moves
     */
    public void clear() {
        moves.clear();
        moveNumber = 1;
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
     * Generate simple move list
     */
    public String getMoveList() {
        if (moves.isEmpty()) {
            return "[No moves recorded]";
        }
        
        StringBuilder list = new StringBuilder();
        list.append("Move History:\n");
        list.append("─".repeat(30)).append("\n");
        
        for (int i = 0; i < moves.size(); i++) {
            int moveNum = i + 1;
            Move move = moves.get(i);
            Color player = (i % 2 == 0) ? Color.BLACK : Color.WHITE;
            
            list.append(String.format("%3d. %s %s\n", 
                moveNum,
                player == Color.BLACK ? "☗" : "☖",
                move.getNotation()));
        }
        
        return list.toString();
    }
    
    /**
     * Export to CSA format (Computer Shogi Association)
     */
    public String toCSAFormat() {
        StringBuilder csa = new StringBuilder();
        csa.append("' Shogi Game Record\n");
        csa.append("N+Sente\n");
        csa.append("N-Gote\n");
        csa.append("$EVENT:Game\n");
        csa.append("$START_TIME:").append(java.time.LocalDateTime.now()).append("\n");
        
        for (Move move : moves) {
            csa.append(moveToCSA(move)).append("\n");
        }
        
        return csa.toString();
    }
    
    private String moveToCSA(Move move) {
        // CSA format: +7776FU (from77 to76 piece)
        // or: +00P*55 (drop)
        
        if (move.isDrop()) {
            return String.format("+00%s*%s", 
                getPieceCSA(move.getMovedPiece()),
                positionToCSA(move.getTo()));
        }
        
        return String.format("+%s%s%s",
            positionToCSA(move.getFrom()),
            positionToCSA(move.getTo()),
            getPieceCSA(move.getMovedPiece()));
    }
    
    private String positionToCSA(Position pos) {
        // CSA uses 1-9 for columns (left to right) and 1-9 for rows (top to bottom)
        int col = pos.getCol() + 1;
        int row = pos.getRow() + 1;
        return String.format("%d%d", col, row);
    }
    
    private String getPieceCSA(ShogiPiece piece) {
        String className = piece.getClass().getSimpleName();
        
        switch (className) {
            case "King": return "OU";
            case "Rook": return piece.isPromoted() ? "RY" : "HI";
            case "Bishop": return piece.isPromoted() ? "UM" : "KA";
            case "GoldGeneral": return "KI";
            case "SilverGeneral": return piece.isPromoted() ? "NG" : "GI";
            case "Knight": return piece.isPromoted() ? "NK" : "KE";
            case "Lance": return piece.isPromoted() ? "NY" : "KY";
            case "Pawn": return piece.isPromoted() ? "TO" : "FU";
            default: return "??";
        }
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
