package Shogi.pieces;

import Shogi.Color;
import Shogi.Position;
import Shogi.Board;

// Pawn.java
public class Pawn extends ShogiPiece {
    
    public Pawn(Color color) {
        super(color);
    }
    
    @Override
    public boolean isValidMove(Position from, Position to, Board board) {
        if (promoted) {
            // Promoted pawn moves like gold
            GoldGeneral tempGold = new GoldGeneral(color);
            return tempGold.isValidMove(from, to, board);
        }
        
        int rowDiff = to.getRow() - from.getRow();
        int colDiff = to.getCol() - from.getCol();
        
        if (colDiff != 0) {
            return false;
        }
        
        // Adjust for color direction
        if (color == Color.WHITE) {
            rowDiff = -rowDiff;
        }
        
        // Pawn moves one square forward (toward opponent)
        // After adjustment, forward is always negative rowDiff
        return rowDiff == -1;
    }
    
    @Override
    public boolean canPromote(Position from, Position to) {
        return true;
    }
    
    @Override
    public String getDisplaySymbol() {
        if (promoted) {
            return "+成歩";
        }
        return getSymbol();
    }
    
    @Override
    public String getSymbol() {
        return "歩兵";
    }
    
    @Override
    public String getHandNotation() {
        return "P";
    }
}