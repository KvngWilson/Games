package Chess.pieces;

import Chess.Board;
import Chess.Color;
import Chess.Position;

public class King extends Piece {

    public King(Color color) {
        super(color);
    }

    @Override
    public boolean isValidMove(Position from, Position to, Board board) {
        int rowDiff = Math.abs(to.getRow() - from.getRow());
        int colDiff = Math.abs(to.getCol() - from.getCol());

        // King moves (one square in any direction)
        if (rowDiff + colDiff > 0 && rowDiff <= 1 && colDiff <= 1 && canMoveTo(to, board)) {
            return true;
        }

        // Castling
        if (rowDiff == 0 && colDiff == 2 && !hasMoved() && isValidCastling(from, to, board)) {
            return true;
        }
        return false;
    }

    private boolean canMoveTo(Position to, Board board) {
        Piece targetPiece = board.getPiece(to);
        return targetPiece == null || targetPiece.getColor() != this.getColor();
    }

    private boolean isValidCastling(Position from, Position to, Board board) {
        int homeRow = color == Color.WHITE ? 7 : 0;
        if (from.getRow() != homeRow || from.getCol() != 4 || to.getRow() != homeRow)
            return false;
        int direction = Integer.signum(to.getCol() - from.getCol());
        int rookCol = direction > 0 ? 7 : 0;
        Piece rook = board.getPiece(new Position(homeRow, rookCol));
        if (!(rook instanceof Rook) || rook.getColor() != color || rook.hasMoved())
            return false;
        for (int c = from.getCol() + direction; c != rookCol; c += direction) {
            if (!board.isEmpty(new Position(homeRow, c)))
                return false;
        }
        Color enemy = color == Color.WHITE ? Color.BLACK : Color.WHITE;
        return !board.isSquareAttacked(from, enemy)
                && !board.isSquareAttacked(new Position(homeRow, 4 + direction), enemy)
                && !board.isSquareAttacked(to, enemy);
    }

    @Override
    public char getSymbol() {
        return (color == Color.WHITE) ? '♔' : '♚';
    }
}
