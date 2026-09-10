package Shogi.pieces;

import Shogi.Color;
import Shogi.Position;
import Shogi.Board;

// Knight.java
public class Knight extends ShogiPiece {
    
    public Knight(Color color) {
        super(color);
    }
    
    @Override
    public boolean isValidMove(Position from, Position to, Board board) {
        if (promoted) {
            // Promoted knight moves like gold
            GoldGeneral tempGold = new GoldGeneral(color);
            return tempGold.isValidMove(from, to, board);
        }
        
        int rowDiff = to.getRow() - from.getRow();
        int colDiff = Math.abs(to.getCol() - from.getCol());
        
        // Adjust for color direction
        if (color == Color.WHITE) {
            rowDiff = -rowDiff;
        }
        
        // Knight moves: two squares forward, one square left or right
        return rowDiff == -2 && colDiff == 1;
    }
    
    @Override
    public boolean canPromote(Position from, Position to) {
        return true;
    }
    
    @Override
    public String getDisplaySymbol() {
        if (promoted) {
            return "+成桂";
        }
        return getSymbol();
    }
    
    @Override
    public String getSymbol() {
        return "桂馬";
    }
    
    @Override
    public String getHandNotation() {
        return "N";
    }
}
