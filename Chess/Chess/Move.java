package Chess;

import Chess.pieces.*;
import java.util.Objects;

/** Immutable move, including the actual promotion choice and contextual SAN. */
public final class Move {
    private final Position from, to;
    private final Piece movedPiece, capturedPiece;
    private final Board.Promotion promotion;
    private final String notation;

    private Move(Position from, Position to, Piece movedPiece, Piece capturedPiece, Board.Promotion promotion,
            String notation) {
        this.from = Objects.requireNonNull(from);
        this.to = Objects.requireNonNull(to);
        this.movedPiece = Objects.requireNonNull(movedPiece).copy();
        this.capturedPiece = capturedPiece == null ? null : capturedPiece.copy();
        this.promotion = promotion;
        this.notation = Objects.requireNonNull(notation);
    }

    public Position getFrom() {
        return from;
    }

    public Position getTo() {
        return to;
    }

    public Piece getMovedPiece() {
        return movedPiece.copy();
    }

    public Piece getCapturedPiece() {
        return capturedPiece == null ? null : capturedPiece.copy();
    }

    public boolean isCapture() {
        return capturedPiece != null;
    }

    public Board.Promotion getPromotion() {
        return promotion;
    }

    public String getNotation() {
        return notation;
    }

    private static String letter(Piece p) {
        return p instanceof Knight ? "N"
                : p instanceof Bishop ? "B"
                        : p instanceof Rook ? "R" : p instanceof Queen ? "Q" : p instanceof King ? "K" : "";
    }

    private static String promotionLetter(Board.Promotion p) {
        return switch (p) {
            case KNIGHT -> "N";
            case BISHOP -> "B";
            case ROOK -> "R";
            case QUEEN -> "Q";
        };
    }

    public String uci() {
        return from.toString() + to
                + (promotion == null ? "" : promotionLetter(promotion).toLowerCase(java.util.Locale.ROOT));
    }

    public static Move describe(Board before, Board after, Position from, Position to, Board.Promotion choice) {
        Piece moving = before.getPiece(from), captured = before.getCapturedPiece(from, to);
        Board.Promotion promotion = moving instanceof Pawn pawn && pawn.shouldPromote(to) ? choice : null;
        String san;
        if (moving instanceof King && Math.abs(from.getCol() - to.getCol()) == 2)
            san = to.getCol() > from.getCol() ? "O-O" : "O-O-O";
        else {
            String prefix = letter(moving);
            if (!(moving instanceof Pawn)) {
                boolean ambiguous = false, sameFile = false, sameRank = false;
                for (int r = 0; r < 8; r++)
                    for (int c = 0; c < 8; c++) {
                        Position alternate = new Position(r, c);
                        Piece candidate = before.getPiece(alternate);
                        if (!alternate.equals(from) && candidate != null && candidate.getClass() == moving.getClass()
                                && candidate.getColor() == moving.getColor() && before.isLegalMove(alternate, to)) {
                            ambiguous = true;
                            sameFile |= c == from.getCol();
                            sameRank |= r == from.getRow();
                        }
                    }
                if (ambiguous)
                    prefix += !sameFile ? from.toString().substring(0, 1)
                            : !sameRank ? from.toString().substring(1) : from.toString();
            } else if (captured != null)
                prefix = from.toString().substring(0, 1);
            san = prefix + (captured != null ? "x" : "") + to
                    + (promotion == null ? "" : "=" + promotionLetter(promotion));
        }
        Color opponent = after.getSideToMove();
        if (after.isInCheck(opponent))
            san += after.hasLegalMoves(opponent) ? "+" : "#";
        return new Move(from, to, moving, captured, promotion, san);
    }

    @Override
    public String toString() {
        return notation + " (" + from + " -> " + to + ")";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Move m && from.equals(m.from) && to.equals(m.to) && promotion == m.promotion;
    }

    @Override
    public int hashCode() {
        return Objects.hash(from, to, promotion);
    }
}
