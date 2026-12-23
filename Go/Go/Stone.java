// Stone.java - Stone colors
package Go;

public enum Stone {
    BLACK("●"), WHITE("○"), EMPTY("·");

    private String symbol;

    Stone(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    public Stone opposite() {
        if (this == BLACK) {
            return WHITE;
        }
        if (this == WHITE) {
            return BLACK;
        }
        return EMPTY;
    }
}
