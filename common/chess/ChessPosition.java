package common.chess;

import common.Position;

/**
 * Chess-specific position implementation with algebraic notation support
 */
public class ChessPosition extends Position {
    /**
     * Create position from row and column
     */
    public ChessPosition(int row, int col) {
        super(row, col, 8);
    }

    /**
     * Create position from algebraic notation (e.g., "e4", "Nf3")
     * @param notation Algebraic notation string
     */
    public ChessPosition(String notation) {
        super(0, 0, 8);
        parseAlgebraic(notation);
    }

    /**
     * Parse algebraic notation
     */
    private void parseAlgebraic(String notation) {
        if (notation == null) {
            throw new IllegalArgumentException("Invalid notation: null");
        }

        String trimmed = notation.trim();
        if (trimmed.length() < 2) {
            throw new IllegalArgumentException("Invalid notation: " + notation);
        }

        // Extract the square (last 2 characters for moves like "Nf3")
        String square = trimmed.substring(trimmed.length() - 2);

        char colChar = square.charAt(0);
        char rowChar = square.charAt(1);

        this.col = colChar - 'a';
        this.row = 8 - (rowChar - '0');

        if (this.row < 0 || this.row >= boardSize || this.col < 0 || this.col >= boardSize) {
            throw new IllegalArgumentException("Position out of bounds: " + notation);
        }
    }

    /**
     * Convert to algebraic notation
     */
    public String toAlgebraic() {
        char colChar = (char) ('a' + col);
        char rowChar = (char) ('8' - row);
        return "" + colChar + rowChar;
    }

    @Override
    public String toString() {
        return toAlgebraic();
    }
}
