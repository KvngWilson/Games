package Shogi.pieces;

import Shogi.Color;
import Shogi.Position;
import Shogi.Board;

// Lance.java
public class Lance extends ShogiPiece {
    
    public Lance(Color color) {
        super(color);
    }
    
    @Override
    public boolean isValidMove(Position from, Position to, Board board) {
        if (promoted) {
            // Promoted lance moves like gold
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
        
        // Lance moves straight forward any number of squares
        // Forward means rowDiff < 0 for BLACK (toward row 0), rowDiff > 0 after adjustment for WHITE
        if (rowDiff >= 0) {
            return false;
        }
        
        // Check if path is clear
        int step = (color == Color.BLACK) ? -1 : 1;
        int currentRow = from.getRow() + step;
        
        while (currentRow != to.getRow()) {
            if (!board.isEmpty(new Position(currentRow, from.getCol()))) {
                return false;
            }
            currentRow += step;
        }
        
        return true;
    }
    
    @Override
    public boolean canPromote(Position from, Position to) {
        return true;
    }
    
    @Override
    public String getDisplaySymbol() {
        if (promoted) {
            return "+成香";
        }
        return getSymbol();
    }
    
    @Override
    public String getSymbol() {
        return "香車";
    }
    
    @Override
    public String getHandNotation() {
        return "L";
    }
}
