package Shogi.pieces;

import Shogi.Color;
import Shogi.Position;
import Shogi.Board;

// King.java
public class King extends ShogiPiece {
    
    public King(Color color) {
        super(color);
    }
    
    @Override
    public boolean isValidMove(Position from, Position to, Board board) {
        int rowDiff = Math.abs(to.getRow() - from.getRow());
        int colDiff = Math.abs(to.getCol() - from.getCol());
        
        // King moves one square in any direction
        return (rowDiff <= 1 && colDiff <= 1) && !(rowDiff == 0 && colDiff == 0);
    }
    
    @Override
    public boolean canPromote(Position from, Position to) {
        return false; // King cannot promote
    }
    
    @Override
    public String getSymbol() {
        return (color == Color.BLACK) ? "玉王" : "王玉";
    }
    
    @Override
    public String getHandNotation() {
        return "K";
    }
}
