package Chess;

import Chess.pieces.Piece;

/**
 * Represents a single chess move with algebraic notation support
 */
public class Move {
    private Position from;
    private Position to;
    private Piece movedPiece;
    private Piece capturedPiece;
    private String notation; // Standard algebraic notation (SAN)
    private long timestamp;

    public Move(Position from, Position to, Piece movedPiece, Piece capturedPiece) {
        this.from = from;
        this.to = to;
        this.movedPiece = movedPiece;
        this.capturedPiece = capturedPiece;
        this.timestamp = System.currentTimeMillis();
    }

    public Position getFrom() {
        return from;
    }

    public Position getTo() {
        return to;
    }

    public Piece getMovedPiece() {
        return movedPiece;
    }

    public Piece getCapturedPiece() {
        return capturedPiece;
    }

    public boolean isCapture() {
        return capturedPiece != null;
    }

    public void setNotation(String notation) {
        this.notation = notation;
    }

    public String getNotation() {
        return notation;
    }

    public long getTimestamp() {
        return timestamp;
    }

    /**
     * Generate simple algebraic notation for the move
     */
    public String generateNotation() {
        if (notation != null) {
            return notation;
        }

        StringBuilder sb = new StringBuilder();

        // Add piece symbol (except for pawns)
        String pieceName = movedPiece.getClass().getSimpleName();
        if (!pieceName.equals("Pawn")) {
            char symbol = movedPiece.getSymbol();
            sb.append(Character.toUpperCase(symbol));
        }

        // Add capture notation
        if (capturedPiece != null) {
            if (pieceName.equals("Pawn")) {
                sb.append(from.toString().charAt(0)); // file of origin for pawn captures
            }
            sb.append("x");
        }

        // Add destination square
        sb.append(to.toString());

        return sb.toString();
    }

    @Override
    public String toString() {
        String not = notation != null ? notation : generateNotation();
        return not + " (" + from + " -> " + to + ")";
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Move)) {
            return false;
        }
        Move other = (Move) obj;
        return from.equals(other.from) && to.equals(other.to);
    }

    @Override
    public int hashCode() {
        return from.hashCode() * 31 + to.hashCode();
    }
}
