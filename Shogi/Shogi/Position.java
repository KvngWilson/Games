package Shogi;

// Position.java
public class Position {
    private int row;  // 0-8 (0 is top rank for white, 8 is bottom for black)
    private int col;  // 0-8 (a-i)
    
    public Position(int row, int col) {
        this.row = row;
        this.col = col;
    }
    
    public Position(String notation) {
        if (notation.length() != 2) {
            throw new IllegalArgumentException("Invalid position: " + notation);
        }
        
        char colChar = notation.charAt(0);
        char rowChar = notation.charAt(1);
        
        this.col = colChar - 'a';
        this.row = 9 - (rowChar - '0');
        
        if (this.row < 0 || this.row > 8 || this.col < 0 || this.col > 8) {
            throw new IllegalArgumentException("Position out of bounds: " + notation);
        }
    }
    
    public int getRow() { return row; }
    public int getCol() { return col; }
    
    public String toString() {
        char colChar = (char) ('a' + col);
        return "" + colChar + (9 - row);
    }
    
    public String toAlgebraic() {
        return toString();
    }
    
    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Position)) return false;
        Position other = (Position) obj;
        return this.row == other.row && this.col == other.col;
    }
    
    @Override
    public int hashCode() {
        return row * 9 + col;
    }
}