package common.go;

import common.Position;

/**
 * Go-specific position implementation
 * Supports Go coordinate system (skips 'I')
 */
public class GoPosition extends Position {
    /**
     * Create position from row and column
     * @param row Row index (0-based)
     * @param col Column index (0-based)
     * @param boardSize Board size (9, 13, or 19)
     */
    public GoPosition(int row, int col, int boardSize) {
        super(row, col, boardSize);
    }

    /**
     * Convert to Go notation (e.g., "K10", "D4")
     * Note: Skip 'I' in Go coordinate system
     */
    public String toGoNotation() {
        char colChar = (char) ('A' + col);
        if (colChar >= 'I') {
            colChar++; // Skip I in Go coordinates
        }
        return "" + colChar + (row + 1);
    }

    @Override
    public String toString() {
        return toGoNotation();
    }
}
