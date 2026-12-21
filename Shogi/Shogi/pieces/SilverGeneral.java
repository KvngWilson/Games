package Shogi.pieces;

import Shogi.Color;
import Shogi.Position;
import Shogi.Board;

// SilverGeneral.java
public class SilverGeneral extends ShogiPiece {
    
    public SilverGeneral(Color color) {
        super(color);
    }
    
    @Override
    public boolean isValidMove(Position from, Position to, Board board) {
        int rowDiff = to.getRow() - from.getRow();
        int colDiff = to.getCol() - from.getCol();
        
        if (promoted) {
            // Promoted silver moves like gold
            GoldGeneral tempGold = new GoldGeneral(color);
            return tempGold.isValidMove(from, to, board);
        }
        
        // Adjust for color direction
        if (color == Color.WHITE) {
            rowDiff = -rowDiff;
        }
        
        // Silver moves: one square diagonally or one square straight forward
        if (Math.abs(rowDiff) > 1 || Math.abs(colDiff) > 1) {
            return false;
        }
        
        // Valid moves: forward, diagonally forward, diagonally backward
        return (rowDiff == -1 && colDiff == 0) ||   // Forward
               (rowDiff == -1 && Math.abs(colDiff) == 1) || // Diagonally forward
               (rowDiff == 1 && Math.abs(colDiff) == 1);  // Diagonally backward
    }
    
    @Override
    public boolean canPromote(Position from, Position to) {
        return true;
    }
    
    @Override
    public String getDisplaySymbol() {
        if (promoted) {
            return "+成銀";
        }
        return getSymbol();
    }
    
    @Override
    public String getSymbol() {
        return "銀將";
    }
    
    @Override
    public String getHandNotation() {
        return "S";
    }
}
