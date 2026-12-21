package common;

/**
 * Generic Position class representing a location on a game board
 * Supports various board sizes and coordinate systems
 */
public class Position {
    protected int row;
    protected int col;
    protected final int boardSize;

    /**
     * Create a position with explicit row and column
     * @param row Row index (0-based)
     * @param col Column index (0-based)
     * @param boardSize Size of the board
     */
    public Position(int row, int col, int boardSize) {
        if (row < 0 || row >= boardSize || col < 0 || col >= boardSize) {
            throw new IllegalArgumentException("Position out of bounds: (" + row + ", " + col + ")");
        }
        this.row = row;
        this.col = col;
        this.boardSize = boardSize;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getBoardSize() {
        return boardSize;
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Position)) return false;
        Position other = (Position) obj;
        return this.row == other.row && this.col == other.col;
    }

    @Override
    public int hashCode() {
        return row * boardSize + col;
    }

    @Override
    public String toString() {
        return "(" + row + ", " + col + ")";
    }
}
