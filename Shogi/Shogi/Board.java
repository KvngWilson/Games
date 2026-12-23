package Shogi;

import Shogi.pieces.Bishop;
import Shogi.pieces.GoldGeneral;
import Shogi.pieces.King;
import Shogi.pieces.Knight;
import Shogi.pieces.Lance;
import Shogi.pieces.Pawn;
import Shogi.pieces.Rook;
import Shogi.pieces.ShogiPiece;
import Shogi.pieces.SilverGeneral;

// Board.java - Shogi board
public class Board {

    private final ShogiPiece[][] squares;

    public Board() {
        squares = new ShogiPiece[9][9];
    }

    public void setupInitialPosition() {
        // Clear board
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                squares[row][col] = null;
            }
        }

        // Setup sente (black) pieces
        // First rank
        squares[8][0] = new Lance(Color.BLACK);
        squares[8][1] = new Knight(Color.BLACK);
        squares[8][2] = new SilverGeneral(Color.BLACK);
        squares[8][3] = new GoldGeneral(Color.BLACK);
        squares[8][4] = new King(Color.BLACK);
        squares[8][5] = new GoldGeneral(Color.BLACK);
        squares[8][6] = new SilverGeneral(Color.BLACK);
        squares[8][7] = new Knight(Color.BLACK);
        squares[8][8] = new Lance(Color.BLACK);

        // Second rank - rook and bishop
        squares[7][1] = new Bishop(Color.BLACK);
        squares[7][7] = new Rook(Color.BLACK);

        // Third rank - pawns
        for (int col = 0; col < 9; col++) {
            squares[6][col] = new Pawn(Color.BLACK);
        }

        // Setup gote (white) pieces (reversed)
        squares[0][0] = new Lance(Color.WHITE);
        squares[0][1] = new Knight(Color.WHITE);
        squares[0][2] = new SilverGeneral(Color.WHITE);
        squares[0][3] = new GoldGeneral(Color.WHITE);
        squares[0][4] = new King(Color.WHITE);
        squares[0][5] = new GoldGeneral(Color.WHITE);
        squares[0][6] = new SilverGeneral(Color.WHITE);
        squares[0][7] = new Knight(Color.WHITE);
        squares[0][8] = new Lance(Color.WHITE);

        squares[1][7] = new Bishop(Color.WHITE);
        squares[1][1] = new Rook(Color.WHITE);

        for (int col = 0; col < 9; col++) {
            squares[2][col] = new Pawn(Color.WHITE);
        }
    }

    public String display() {
        StringBuilder sb = new StringBuilder();
        sb.append("    a   b   c   d   e   f   g   h   i\n");
        sb.append("  +---+---+---+---+---+---+---+---+---+\n");

        for (int row = 0; row < 9; row++) {
            sb.append((9 - row)).append(" |");
            for (int col = 0; col < 9; col++) {
                ShogiPiece piece = squares[row][col];
                if (piece == null) {
                    sb.append("   |");
                } else {
                    sb.append(" ").append(piece.getDisplaySymbol()).append("|");
                }
            }
            sb.append(" ").append((9 - row)).append("\n");
            sb.append("  +---+---+---+---+---+---+---+---+---+\n");
        }
        sb.append("    a   b   c   d   e   f   g   h   i");

        return sb.toString();
    }

    public ShogiPiece getPiece(Position pos) {
        return squares[pos.getRow()][pos.getCol()];
    }

    public void setPiece(Position pos, ShogiPiece piece) {
        squares[pos.getRow()][pos.getCol()] = piece;
    }

    public boolean isEmpty(Position pos) {
        return getPiece(pos) == null;
    }

    public void movePiece(Position from, Position to) {
        ShogiPiece piece = getPiece(from);
        setPiece(to, piece);
        setPiece(from, null);
    }

    public ShogiPiece capturePiece(Position pos) {
        ShogiPiece piece = getPiece(pos);
        setPiece(pos, null);
        return piece;
    }

    public boolean isInBounds(Position pos) {
        return pos.getRow() >= 0 && pos.getRow() < 9 && pos.getCol() >= 0 && pos.getCol() < 9;
    }

    public boolean isInCheck(Color color) {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                ShogiPiece king = squares[r][c];
                if (!(king instanceof King) || king.getColor() != color) {
                    continue;
                }
                Position target = new Position(r, c);
                for (int ar = 0; ar < 9; ar++) {
                    for (int ac = 0; ac < 9; ac++) {
                        ShogiPiece attacker = squares[ar][ac];
                        if (attacker != null && attacker.getColor() != color
                                && attacker.isValidMove(new Position(ar, ac), target, this)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public boolean isLegalMove(Position from, Position to, Color color) {
        if (from == null || to == null || !isInBounds(from) || !isInBounds(to) || from.equals(to)) {
            return false;
        }
        ShogiPiece piece = getPiece(from), target = getPiece(to);
        if (piece == null || piece.getColor() != color || target instanceof King
                || (target != null && target.getColor() == color)
                || !piece.isValidMove(from, to, this)) {
            return false;
        }
        Board next = clone();
        next.movePiece(from, to);
        return !next.isInCheck(color);
    }

    public boolean hasLegalBoardMove(Color color) {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                ShogiPiece piece = squares[r][c];
                if (piece == null || piece.getColor() != color) {
                    continue;
                }
                Position from = new Position(r, c);
                for (int tr = 0; tr < 9; tr++) {
                    for (int tc = 0; tc < 9; tc++) {
                        if (isLegalMove(from, new Position(tr, tc), color)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public boolean isLegalDrop(ShogiPiece piece, Position to, Color color) {
        if (piece == null || piece instanceof King || to == null || !isInBounds(to) || !isEmpty(to)) {
            return false;
        }
        int distance = color == Color.BLACK ? to.getRow() : 8 - to.getRow();
        if ((piece instanceof Pawn || piece instanceof Lance) && distance == 0) {
            return false;
        }
        if (piece instanceof Knight && distance < 2) {
            return false;
        }
        if (piece instanceof Pawn) {
            for (int r = 0; r < 9; r++) {
                ShogiPiece p = squares[r][to.getCol()];
                if (p instanceof Pawn && p.getColor() == color && !p.isPromoted()) {
                    return false;
                }
            }
        }
        Board next = clone();
        ShogiPiece dropped = piece.copy();
        dropped.setColor(color);
        dropped.setPromoted(false);
        next.setPiece(to, dropped);
        if (next.isInCheck(color)) {
            return false;
        }
        if (dropped instanceof Pawn) {
            Color opponent = color == Color.BLACK ? Color.WHITE : Color.BLACK;
            Position attacked = new Position(to.getRow() + (color == Color.BLACK ? -1 : 1), to.getCol());
            // An adjacent pawn check cannot be blocked by a defensive drop.
            if (next.isInBounds(attacked) && next.getPiece(attacked) instanceof King
                    && next.getPiece(attacked).getColor() == opponent && !next.hasLegalBoardMove(opponent)) {
                return false;
            }
        }
        return true;
    }

    public boolean hasLegalMoves(Player player) {
        Color color = player.getColor();
        if (hasLegalBoardMove(color)) {
            return true;
        }
        for (String code : player.getHandCounts().keySet()) {
            ShogiPiece piece = player.getFromHand(code);
            for (int r = 0; r < 9; r++) {
                for (int c = 0; c < 9; c++) {
                    if (isLegalDrop(piece, new Position(r, c), color)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean canPromoteMove(Position from, Position to) {
        ShogiPiece p = getPiece(from);
        return p != null && !p.isPromoted() && p.canPromote(from, to)
                && (isInPromotionZone(from, p.getColor()) || isInPromotionZone(to, p.getColor()));
    }

    public boolean requiresPromotion(Position from, Position to) {
        ShogiPiece moving = getPiece(from);
        if (moving == null || moving.isPromoted()) {
            return false;
        }
        int last = moving.getColor() == Color.BLACK ? 0 : 8;
        return ((moving instanceof Pawn || moving instanceof Lance) && to.getRow() == last)
                || (moving instanceof Knight && Math.abs(to.getRow() - last) < 2);
    }

    /**
     * Shared controller-independent move application. Null indicates rejection.
     */
    public Move play(Player player, Position from, Position to, boolean promote) {
        if (player == null || !isLegalMove(from, to, player.getColor())) {
            return null;
        }
        ShogiPiece moving = getPiece(from);
        boolean promotion = promote || requiresPromotion(from, to);
        if (promotion && !canPromoteMove(from, to)) {
            return null;
        }
        ShogiPiece victim = getPiece(to);
        ShogiPiece captured = victim == null ? null : victim.copy();
        if (victim != null) {
            victim.setPromoted(false);
            victim.setColor(player.getColor());
            player.addToHand(victim);
        }
        movePiece(from, to);
        if (promotion) {
            moving.promote();
        }
        return new Move(from, to, moving.copy(), captured, promotion);
    }

    public Move drop(Player player, String code, Position to) {
        if (player == null || code == null) {
            return null;
        }
        ShogiPiece piece = player.getFromHand(code);
        if (!isLegalDrop(piece, to, player.getColor())) {
            return null;
        }
        piece.setColor(player.getColor());
        piece.setPromoted(false);
        setPiece(to, piece);
        player.removeFromHand(code);
        return new Move(to, piece.copy());
    }

    public boolean isInPromotionZone(Position pos, Color color) {
        if (color == Color.BLACK) {
            return pos.getRow() <= 2; // Black's promotion zone (top 3 ranks)
        } else {
            return pos.getRow() >= 6; // White's promotion zone (bottom 3 ranks)
        }
    }

    /**
     * Generate SFEN (Shogi Forsyth-Edwards Notation) string for current
     * position Format: position side_to_move hand_pieces move_count
     */
    public String toSFEN() {
        StringBuilder sfen = new StringBuilder();

        // Board position
        for (int row = 0; row < 9; row++) {
            int emptyCount = 0;
            for (int col = 0; col < 9; col++) {
                ShogiPiece piece = squares[row][col];
                if (piece == null) {
                    emptyCount++;
                } else {
                    if (emptyCount > 0) {
                        sfen.append(emptyCount);
                        emptyCount = 0;
                    }
                    sfen.append(pieceToSFEN(piece));
                }
            }
            if (emptyCount > 0) {
                sfen.append(emptyCount);
            }
            if (row < 8) {
                sfen.append("/");
            }
        }

        return sfen.toString();
    }

    private String pieceToSFEN(ShogiPiece piece) {
        String symbol = "";
        String className = piece.getClass().getSimpleName();

        switch (className) {
            case "King":
                symbol = "k";
                break;
            case "Rook":
                symbol = piece.isPromoted() ? "+r" : "r";
                break;
            case "Bishop":
                symbol = piece.isPromoted() ? "+b" : "b";
                break;
            case "GoldGeneral":
                symbol = "g";
                break;
            case "SilverGeneral":
                symbol = piece.isPromoted() ? "+s" : "s";
                break;
            case "Knight":
                symbol = piece.isPromoted() ? "+n" : "n";
                break;
            case "Lance":
                symbol = piece.isPromoted() ? "+l" : "l";
                break;
            case "Pawn":
                symbol = piece.isPromoted() ? "+p" : "p";
                break;
            default:
                symbol = "?";
                break;
        }

        // Uppercase for black pieces, lowercase for white
        if (piece.getColor() == Color.BLACK) {
            symbol = symbol.toUpperCase();
        }

        return symbol;
    }

    /**
     * Clone the board
     */
    public Board clone() {
        Board cloned = new Board();
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                cloned.squares[row][col] = squares[row][col] == null ? null : squares[row][col].copy();
            }
        }
        return cloned;
    }
}
