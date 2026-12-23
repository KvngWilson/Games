package Shogi.pieces;

import Shogi.Board;
import Shogi.Color;
import Shogi.Position;

// GoldGeneral.java
public class GoldGeneral extends ShogiPiece {

    public GoldGeneral(Color color) {
        super(color);
    }

    @Override
    public boolean isValidMove(Position from, Position to, Board board) {
        int rowDiff = to.getRow() - from.getRow();
        int colDiff = to.getCol() - from.getCol();

        // Adjust for color direction
        if (color == Color.WHITE) {
            rowDiff = -rowDiff;
        }

        // Gold moves: one square in any direction except diagonally backward
        return Math.abs(rowDiff) <= 1 && Math.abs(colDiff) <= 1;
    }

    @Override
    public boolean canPromote(Position from, Position to) {
        return false; // Gold cannot promote
    }

    @Override
    public String getSymbol() {
        return "金將";
    }

    @Override
    public String getHandNotation() {
        return "G";
    }
}
