package common;

/**
 * Generic Color enum for board games
 * Supports various naming conventions
 */
public enum Color {
    FIRST,   // First player (White in Chess, Black/Sente in Shogi, Black in Go)
    SECOND;  // Second player (Black in Chess, White/Gote in Shogi, White in Go)

    /**
     * Get opposite color
     */
    public Color opposite() {
        return this == FIRST ? SECOND : FIRST;
    }

    /**
     * Convert to chess convention
     */
    public String toChess() {
        return this == FIRST ? "White" : "Black";
    }

    /**
     * Convert to shogi convention
     */
    public String toShogi() {
        return this == FIRST ? "Sente (Black)" : "Gote (White)";
    }

    /**
     * Convert to go convention
     */
    public String toGo() {
        return this == FIRST ? "Black" : "White";
    }

    @Override
    public String toString() {
        return this == FIRST ? "First" : "Second";
    }
}
