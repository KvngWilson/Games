package Shogi.pieces;

import Shogi.Board;
import Shogi.Color;
import Shogi.Position;

// ShogiPiece.java - Abstract base class
public abstract class ShogiPiece implements Cloneable {

    protected Color color;
    protected boolean promoted;

    public ShogiPiece(Color color) {
        this.color = color;
        this.promoted = false;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    public boolean isPromoted() {
        return promoted;
    }

    public void setPromoted(boolean promoted) {
        this.promoted = promoted;
    }

    public void promote() {
        this.promoted = true;
    }

    public final ShogiPiece copy() {
        try {
            return (ShogiPiece) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public abstract boolean isValidMove(Position from, Position to, Board board);

    public abstract boolean canPromote(Position from, Position to);

    public abstract String getSymbol();

    public abstract String getHandNotation();

    public String getDisplaySymbol() {
        String symbol = getSymbol();
        if (promoted) {
            return "+" + symbol;
        }
        return symbol;
    }
}
