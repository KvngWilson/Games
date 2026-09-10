package Shogi.pieces;

import Shogi.Color;
import Shogi.Position;
import Shogi.Board;

// Bishop.java
public class Bishop extends ShogiPiece {
    
    public Bishop(Color color) {
        super(color);
    }
    
    @Override
    public boolean isValidMove(Position from, Position to, Board board) {
        int rowDiff = to.getRow() - from.getRow();
        int colDiff = to.getCol() - from.getCol();
        int absRowDiff = Math.abs(rowDiff);
        int absColDiff = Math.abs(colDiff);
        
        if (promoted) {
            // Promoted bishop (Dragon Horse): moves like bishop + one square orthogonally
            // One square orthogonally (horizontal or vertical)
            if ((absRowDiff == 1 && absColDiff == 0) || (absRowDiff == 0 && absColDiff == 1)) {
                return true;
            }
            // Otherwise move like bishop
        }
        
        // Must move diagonally
        if (absRowDiff != absColDiff || absRowDiff == 0) {
            return false;
        }
        
        // Check if path is clear
        int rowStep = Integer.signum(rowDiff);
        int colStep = Integer.signum(colDiff);
        
        int currentRow = from.getRow() + rowStep;
        int currentCol = from.getCol() + colStep;
        
        while (currentRow != to.getRow() && currentCol != to.getCol()) {
            if (!board.isEmpty(new Position(currentRow, currentCol))) {
                return false;
            }
            currentRow += rowStep;
            currentCol += colStep;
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
            return "+馬乘";
        }
        return getSymbol();
    }
    
    @Override
    public String getSymbol() {
        return "角行";
    }
    
    @Override
    public String getHandNotation() {
        return "B";
    }
}
