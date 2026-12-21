package common.shogi;

import common.Position;

/**
 * Shogi-specific position implementation with algebraic notation
 */
public class ShogiPosition extends Position {
    /**
     * Create position from row and column
     */
    public ShogiPosition(int row, int col) {
        super(row, col, 9);
    }

    /**
     * Create position from notation (e.g., "5e", "a3")
     */
    public ShogiPosition(String notation) {
        super(0, 0, 9);
        parseNotation(notation);
    }

    private void parseNotation(String notation) {
        if (notation == null || notation.length() != 2) {
            throw new IllegalArgumentException("Invalid position: " + notation);
        }

        char colChar = notation.charAt(0);
        char rowChar = notation.charAt(1);

        this.col = colChar - 'a';
        this.row = 9 - (rowChar - '0');

        if (this.row < 0 || this.row >= boardSize || this.col < 0 || this.col >= boardSize) {
            throw new IllegalArgumentException("Position out of bounds: " + notation);
        }
    }

    /**
     * Convert to algebraic notation
     */
    public String toAlgebraic() {
        char colChar = (char) ('a' + col);
        return "" + colChar + (9 - row);
    }

    @Override
    public String toString() {
        return toAlgebraic();
    }
}
