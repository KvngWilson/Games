package Chess.pieces;

import Chess.Board;
import Chess.Color;
import Chess.Position;

public abstract class Piece implements Cloneable {
    protected Color color;

    public Piece(Color color) {
        this.color = color;
    }

    public Color getColor() {
        return color;
    }

    private boolean moved;

    public final boolean hasMoved() {
        return moved;
    }

    public final void markMoved() {
        moved = true;
    }

    public final Piece copy() {
        try {
            return (Piece) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public abstract boolean isValidMove(Position from, Position to, Board board);

    public abstract char getSymbol();
}
