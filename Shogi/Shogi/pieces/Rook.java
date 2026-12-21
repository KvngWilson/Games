package Shogi.pieces;

import Shogi.Color;
import Shogi.Position;
import Shogi.Board;

// Rook.java
public class Rook extends ShogiPiece {
    
    public Rook(Color color) {
        super(color);
    }
    
    @Override
    public boolean isValidMove(Position from, Position to, Board board) {
        int rowDiff = to.getRow() - from.getRow();
        int colDiff = to.getCol() - from.getCol();
        
        if (promoted) {
            // Promoted rook (Dragon King): moves like rook + one square diagonally
            int absRowDiff = Math.abs(rowDiff);
            int absColDiff = Math.abs(colDiff);
            
            // One square diagonally
            if (absRowDiff == 1 && absColDiff == 1) {
                return true;
            }
            // Otherwise move like rook
        }
        
        // Must move in straight line
        if (rowDiff != 0 && colDiff != 0) {
            return false;
        }
        
        // Check if path is clear
        int rowStep = Integer.signum(rowDiff);
        int colStep = Integer.signum(colDiff);
        
        int currentRow = from.getRow() + rowStep;
        int currentCol = from.getCol() + colStep;
        
        while (currentRow != to.getRow() || currentCol != to.getCol()) {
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
            return "+竜王";
        }
        return getSymbol();
    }
    
    @Override
    public String getSymbol() {
        return "飛車";
    }
    
    @Override
    public String getHandNotation() {
        return "R";
    }
}
