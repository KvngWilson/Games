package Shogi;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import Shogi.pieces.Bishop;
import Shogi.pieces.GoldGeneral;
import Shogi.pieces.King;
import Shogi.pieces.Knight;
import Shogi.pieces.Lance;
import Shogi.pieces.Pawn;
import Shogi.pieces.Rook;
import Shogi.pieces.ShogiPiece;
import Shogi.pieces.SilverGeneral;

/**
 * Full position codec. Validates syntax and king count, not historical
 * reachability.
 */
public final class SfenCodec {

    private SfenCodec() {
    }

    public record State(Board board, Player sente, Player gote, Color next, int moveNumber) {}

    public static String encode(Board board, Player sente, Player gote, Color next, int moveNumber) {
        if (moveNumber < 1) {
            throw new IllegalArgumentException("Invalid move number");
        }
        StringBuilder hands = new StringBuilder();
        append(hands, sente, true);
        append(hands, gote, false);
        return board.toSFEN() + " " + (next == Color.BLACK ? "b" : "w") + " " + (hands.length() == 0 ? "-" : hands) + " " + moveNumber;
    }

    private static void append(StringBuilder out, Player player, boolean black) {
        Map<String, Integer> hand = player.getHandCounts();
        for (char ch : "RBGSNLP".toCharArray()) {
            int count = hand.getOrDefault(String.valueOf(ch), 0);
            if (count > 0) {
                if (count > 1) {
                    out.append(count);
                
                }out.append(black ? ch : Character.toLowerCase(ch));
            }
        }
    }

    private static ShogiPiece piece(char ch) {
        Color color = Character.isUpperCase(ch) ? Color.BLACK : Color.WHITE;
        return switch (Character.toUpperCase(ch)) {
            case 'K' ->
                new King(color);
            case 'R' ->
                new Rook(color);
            case 'B' ->
                new Bishop(color);
            case 'G' ->
                new GoldGeneral(color);
            case 'S' ->
                new SilverGeneral(color);
            case 'N' ->
                new Knight(color);
            case 'L' ->
                new Lance(color);
            case 'P' ->
                new Pawn(color);
            default ->
                throw new IllegalArgumentException("Invalid SFEN piece");
        };
    }

    public static State decode(String sfen) {
        String[] fields = Objects.requireNonNull(sfen).trim().split("\\s+");
        if (fields.length != 4) {
            throw new IllegalArgumentException("Expected four SFEN fields");
        }
        Board b = new Board();
        Player sente = new Player("Sente", Color.BLACK), gote = new Player("Gote", Color.WHITE);
        String[] ranks = fields[0].split("/", -1);
        if (ranks.length != 9) {
            throw new IllegalArgumentException("Expected nine ranks");
        }
        int bk = 0, wk = 0;
        for (int r = 0; r < 9; r++) {
            int c = 0;
            boolean promoted = false;
            for (char ch : ranks[r].toCharArray()) {
                if (ch == '+') {
                    if (promoted) {
                        throw new IllegalArgumentException("Duplicate promotion marker");
                    
                    }promoted = true;
                    continue;
                }
                if (ch >= '1' && ch <= '9') {
                    if (promoted) {
                        throw new IllegalArgumentException("Promotion before empty square");
                    
                    }c += ch - '0';
                    continue;
                }
                if (c >= 9) {
                    throw new IllegalArgumentException("Rank overflow");
                }
                ShogiPiece p = piece(ch);
                if (p instanceof King) {
                    if (p.getColor() == Color.BLACK) {
                        bk++;
                    } else {
                        wk++;
                
                    }}
                if (promoted && (p instanceof King || p instanceof GoldGeneral)) {
                    throw new IllegalArgumentException("Invalid promoted piece");
                }
                p.setPromoted(promoted);
                promoted = false;
                b.setPiece(new Position(r, c++), p);
            }
            if (promoted || c != 9) {
                throw new IllegalArgumentException("Invalid rank");
            }
        }
        if (bk != 1 || wk != 1) {
            throw new IllegalArgumentException("Expected one king per side");
        }
        Color next = switch (fields[1]) {
            case "b" ->
                Color.BLACK;
            case "w" ->
                Color.WHITE;
            default ->
                throw new IllegalArgumentException("Invalid side");
        };
        if (!fields[2].equals("-")) {
            if (!fields[2].matches("(?:[1-9][0-9]*[RBGSNLPrbgsnlp]|[RBGSNLPrbgsnlp])+")) {
                throw new IllegalArgumentException("Invalid hand");
            }
            int count = 0;
            Set<Character> seen = new HashSet<>();
            for (char ch : fields[2].toCharArray()) {
                if (ch >= '0' && ch <= '9') {
                    count = count * 10 + ch - '0';
                    if (count > 38) {
                        throw new IllegalArgumentException("Too many hand pieces");
                    
                    }continue;
                }
                if (!seen.add(ch)) {
                    throw new IllegalArgumentException("Duplicate hand piece");
                }
                for (int i = 0; i < Math.max(1, count); i++) {
                    ShogiPiece p = piece(ch);
                    (p.getColor() == Color.BLACK ? sente : gote).addToHand(p);
                }
                count = 0;
            }
        }
        if (!fields[3].matches("[1-9][0-9]*")) {
            throw new IllegalArgumentException("Invalid move number");
        }
        return new State(b, sente, gote, next, Integer.parseInt(fields[3]));
    }
}
