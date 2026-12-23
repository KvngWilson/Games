
import java.util.Objects;

/**
 * Dependency-free executable regression checks. Fails fast with nonzero status.
 */
public final class RegressionSuite {

    private static int passed;

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void eq(Object expected, Object actual, String message) {
        check(Objects.equals(expected, actual), message + ": expected " + expected + ", got " + actual);
    }

    private static void test(String name, Runnable body) {
        body.run();
        passed++;
        System.out.println("PASS " + name);
    }

    private static Chess.Position c(String square) {
        return new Chess.Position(square);
    }

    private static void cm(Chess.Board b, String from, String to) {
        check(b.movePiece(c(from), c(to)), "Expected legal chess move " + from + " " + to);
    }

    private static Chess.Board emptyChess() {
        Chess.Board b = new Chess.Board();
        for (int r = 0; r < 8; r++) {
            for (int col = 0; col < 8; col++) {
                b.setPieceAt(new Chess.Position(r, col), null);
            }
        }
        return b;
    }

    private static long perft(Chess.Board board, Chess.Color side, int depth) {
        if (depth == 0) {
            return 1;
        }
        long count = 0;
        for (int r = 0; r < 8; r++) {
            for (int col = 0; col < 8; col++) {
                Chess.Position from = new Chess.Position(r, col);
                Chess.pieces.Piece p = board.getPiece(from);
                if (p == null || p.getColor() != side) {
                    continue;
                }
                for (int tr = 0; tr < 8; tr++) {
                    for (int tc = 0; tc < 8; tc++) {
                        Chess.Position to = new Chess.Position(tr, tc);
                        if (!board.isLegalMove(from, to)) {
                            continue;
                        }
                        Chess.Board copy = board.clone();
                        check(copy.movePiece(from, to), "Generated move rejected");
                        count += perft(copy, side == Chess.Color.WHITE ? Chess.Color.BLACK : Chess.Color.WHITE, depth - 1);
                    }
                }
            }
        }
        return count;
    }

    private static void chess() {
        test("Chess initial full FEN and perft depths 1-3", () -> {
            Chess.Board b = new Chess.Board();
            String start = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
            eq(start, b.getFEN(), "initial FEN");
            eq(20L, perft(b, Chess.Color.WHITE, 1), "perft 1");
            eq(400L, perft(b, Chess.Color.WHITE, 2), "perft 2");
            eq(8902L, perft(b, Chess.Color.WHITE, 3), "perft 3");
            eq(start, b.getFEN(), "perft mutated original");
        });
        test("Chess pawn validation and board copy isolation", () -> {
            Chess.Board b = new Chess.Board();
            Chess.pieces.Piece p = b.getPiece(c("e2"));
            check(p.isValidMove(c("e2"), c("e4"), b), "double move");
            check(!p.hasMoved(), "validation changed pawn");
            Chess.Board copy = b.clone();
            cm(copy, "e2", "e4");
            check(!p.hasMoved(), "clone changed original");
            check(copy.getPiece(c("e4")).hasMoved(), "commit not recorded");
            eq("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1", copy.getFEN(), "post-move FEN");
        });
        test("Chess pinned piece and king capture rejection", () -> {
            Chess.Board b = emptyChess();
            b.setPieceAt(c("e1"), new Chess.pieces.King(Chess.Color.WHITE));
            b.setPieceAt(c("e2"), new Chess.pieces.Rook(Chess.Color.WHITE));
            b.setPieceAt(c("e8"), new Chess.pieces.Rook(Chess.Color.BLACK));
            b.setPieceAt(c("a8"), new Chess.pieces.King(Chess.Color.BLACK));
            String before = b.getFEN();
            check(!b.movePiece(c("e2"), c("d2")), "pin escaped");
            eq(before, b.getFEN(), "illegal move mutated board");
            check(!b.getPiece(c("e2")).hasMoved(), "illegal move changed rook rights");
            b.setPieceAt(c("a7"), new Chess.pieces.Rook(Chess.Color.WHITE));
            check(!b.movePiece(c("a7"), c("a8")), "king captured");
            check(!b.movePiece(c("e1"), new Chess.Position(-1, 0)), "out of bounds accepted");
        });
        test("Chess Fool's mate", () -> {
            Chess.Board b = new Chess.Board();
            cm(b, "f2", "f3");
            cm(b, "e7", "e5");
            cm(b, "g2", "g4");
            cm(b, "d8", "h4");
            check(b.isInCheck(Chess.Color.WHITE), "check missing");
            check(!b.hasLegalMoves(Chess.Color.WHITE), "mate has legal move");
        });
        test("Chess castling through attack and committed rook movement", () -> {
            Chess.Board b = emptyChess();
            b.setPieceAt(c("e1"), new Chess.pieces.King(Chess.Color.WHITE));
            b.setPieceAt(c("h1"), new Chess.pieces.Rook(Chess.Color.WHITE));
            b.setPieceAt(c("a8"), new Chess.pieces.King(Chess.Color.BLACK));
            b.setPieceAt(c("f8"), new Chess.pieces.Rook(Chess.Color.BLACK));
            check(!b.movePiece(c("e1"), c("g1")), "castled through check");
            b.setPieceAt(c("f8"), null);
            cm(b, "e1", "g1");
            check(b.getPiece(c("f1")) instanceof Chess.pieces.Rook, "rook not relocated");
            check(b.getPiece(c("f1")).hasMoved(), "rook flag not committed");
            eq("-", b.getFEN().split(" ")[2], "castling rights");
        });
        test("Chess en passant, expiration and repetition key", () -> {
            Chess.Board b = new Chess.Board();
            cm(b, "e2", "e4");
            cm(b, "a7", "a6");
            cm(b, "e4", "e5");
            cm(b, "d7", "d5");
            check(b.getRepetitionKey().endsWith(" d6"), "legal en passant missing from key");
            check(b.getCapturedPiece(c("e5"), c("d6")) instanceof Chess.pieces.Pawn, "capture record missing");
            Chess.Board expired = b.clone();
            cm(expired, "g1", "f3");
            check(!expired.isLegalMove(c("e5"), c("d6")), "expired en passant accepted");
            cm(b, "e5", "d6");
            check(b.isEmpty(c("d5")), "victim not removed");
            eq("0", b.getFEN().split(" ")[4], "halfmove counter");
        });
        test("Chess en passant cannot expose king", () -> {
            Chess.Board b = emptyChess();
            b.setPieceAt(c("h5"), new Chess.pieces.King(Chess.Color.WHITE));
            b.setPieceAt(c("g5"), new Chess.pieces.Pawn(Chess.Color.WHITE));
            b.setPieceAt(c("a5"), new Chess.pieces.Rook(Chess.Color.BLACK));
            b.setPieceAt(c("a8"), new Chess.pieces.King(Chess.Color.BLACK));
            b.setPieceAt(c("f7"), new Chess.pieces.Pawn(Chess.Color.BLACK));
            cm(b, "f7", "f5");
            check(!b.isLegalMove(c("g5"), c("f6")), "illegal en passant exposes king");
            check(b.getRepetitionKey().endsWith(" -"), "illegal EP in repetition key");
        });
    }

    private static Go.Position g(int r, int c) {
        return new Go.Position(r, c);
    }

    private static void go() {
        test("Go exact simple ko, transactional rejection and pass", () -> {
            Go.Board b = new Go.Board(5);
            for (Go.Position p : new Go.Position[]{g(0, 1), g(1, 0), g(2, 1)}) {
                b.placeStone(p, Go.Stone.BLACK);
            }
            for (Go.Position p : new Go.Position[]{g(1, 1), g(0, 2), g(2, 2), g(1, 3)}) {
                b.placeStone(p, Go.Stone.WHITE);
            }
            eq(Go.Board.MoveResult.OK, b.play(g(1, 2), Go.Stone.BLACK), "capture");
            eq(g(1, 1), b.getKoPoint(), "ko point");
            eq(1, b.getCaptures(Go.Stone.BLACK), "black captures");
            eq(Go.Board.MoveResult.KO, b.play(g(1, 1), Go.Stone.WHITE), "ko rejection");
            eq(Go.Stone.EMPTY, b.getStoneAt(g(1, 1)), "ko mutated state");
            eq(0, b.getCaptures(Go.Stone.WHITE), "ko mutated captures");
            b.pass();
            eq(Go.Board.MoveResult.OK, b.play(g(1, 1), Go.Stone.WHITE), "recapture after pass");
            eq(1, b.getCaptures(Go.Stone.WHITE), "white captures");
        });
        test("Go suicide and non-ko capture", () -> {
            Go.Board b = new Go.Board(5);
            for (Go.Position p : new Go.Position[]{g(0, 1), g(1, 0), g(2, 1), g(1, 2)}) {
                b.placeStone(p, Go.Stone.BLACK);
            }
            eq(Go.Board.MoveResult.SUICIDE, b.play(g(1, 1), Go.Stone.WHITE), "suicide");
            eq(Go.Stone.EMPTY, b.getStoneAt(g(1, 1)), "suicide mutated board");
            Go.Board b2 = new Go.Board(5);
            b2.placeStone(g(0, 0), Go.Stone.WHITE);
            b2.placeStone(g(1, 0), Go.Stone.BLACK);
            eq(Go.Board.MoveResult.OK, b2.play(g(0, 1), Go.Stone.BLACK), "capture");
            eq(null, b2.getKoPoint(), "false ko");
            eq(1, b2.getCaptures(Go.Stone.BLACK), "capture count");
        });
        test("Go connected territory and neutral region", () -> {
            Go.Board b = new Go.Board(5);
            for (int r = 0; r < 5; r++) {
                for (int c = 0; c < 5; c++) {
                    if (r == 0 || r == 4 || c == 0 || c == 4) {
                        b.placeStone(g(r, c), Go.Stone.BLACK);
                    }
                }
            }
            eq(9, b.countTerritory(Go.Stone.BLACK), "multi-point territory");
            b.placeStone(g(2, 2), Go.Stone.WHITE);
            eq(0, b.countTerritory(Go.Stone.BLACK), "mixed border");
            eq(0, b.countTerritory(Go.Stone.WHITE), "mixed border");
        });
    }

    private static Shogi.Position s(int r, int c) {
        return new Shogi.Position(r, c);
    }

    private static void shogi() {
        test("Shogi king safety and clone isolation", () -> {
            Shogi.Board b = new Shogi.Board();
            b.setPiece(s(8, 4), new Shogi.pieces.King(Shogi.Color.BLACK));
            b.setPiece(s(7, 4), new Shogi.pieces.GoldGeneral(Shogi.Color.BLACK));
            b.setPiece(s(0, 4), new Shogi.pieces.Rook(Shogi.Color.WHITE));
            b.setPiece(s(0, 0), new Shogi.pieces.King(Shogi.Color.WHITE));
            check(!b.isLegalMove(s(7, 4), s(7, 3), Shogi.Color.BLACK), "pinned gold escaped");
            check(b.isLegalMove(s(7, 4), s(6, 4), Shogi.Color.BLACK), "legal block rejected");
            Shogi.Board copy = b.clone();
            copy.getPiece(s(0, 4)).promote();
            check(!b.getPiece(s(0, 4)).isPromoted(), "clone promotion leaked");
        });
        test("Shogi legal defensive drop and nifu/dead rank", () -> {
            Shogi.Board b = new Shogi.Board();
            b.setPiece(s(8, 4), new Shogi.pieces.King(Shogi.Color.BLACK));
            b.setPiece(s(0, 4), new Shogi.pieces.Rook(Shogi.Color.WHITE));
            b.setPiece(s(0, 0), new Shogi.pieces.King(Shogi.Color.WHITE));
            check(b.isInCheck(Shogi.Color.BLACK), "check missing");
            Shogi.pieces.Pawn p = new Shogi.pieces.Pawn(Shogi.Color.WHITE);
            check(b.isLegalDrop(p, s(4, 4), Shogi.Color.BLACK), "defensive drop rejected");
            check(!b.isLegalDrop(p, s(4, 3), Shogi.Color.BLACK), "non-blocking drop accepted");
            b.setPiece(s(6, 4), new Shogi.pieces.Pawn(Shogi.Color.BLACK));
            check(!b.isLegalDrop(p, s(4, 4), Shogi.Color.BLACK), "nifu accepted");
            check(!b.isLegalDrop(p, s(0, 3), Shogi.Color.BLACK), "dead rank accepted");
        });
        test("Shogi pawn-drop mate restriction", () -> {
            Shogi.Board b = new Shogi.Board();
            b.setPiece(s(0, 4), new Shogi.pieces.King(Shogi.Color.WHITE));
            b.setPiece(s(8, 8), new Shogi.pieces.King(Shogi.Color.BLACK));
            b.setPiece(s(2, 4), new Shogi.pieces.GoldGeneral(Shogi.Color.BLACK));
            b.setPiece(s(0, 3), new Shogi.pieces.Lance(Shogi.Color.WHITE));
            b.setPiece(s(0, 5), new Shogi.pieces.Lance(Shogi.Color.WHITE));
            Shogi.pieces.Pawn p = new Shogi.pieces.Pawn(Shogi.Color.BLACK);
            check(!b.isLegalDrop(p, s(1, 4), Shogi.Color.BLACK), "pawn-drop mate accepted");
            b.setPiece(s(0, 3), null);
            check(b.isLegalDrop(p, s(1, 4), Shogi.Color.BLACK), "non-mating pawn check rejected");
        });
    }

    public static void main(String[] args) {
        chess();
        go();
        shogi();
        test("Stockfish UCI handshake using fake process", () -> {
            System.setProperty("games.stockfish.path", args[0]);
            Chess.ChessEngine engine = null;
            try {
                engine = new Chess.ChessEngine();
                check(engine.isEngineReady(), "handshake not ready");
                eq("e2e4", engine.getBestMove(new Chess.Board().getFEN()), "bestmove");
            } catch (java.io.IOException e) {
                throw new AssertionError(e);
            } finally {
                if (engine != null) {
                    engine.shutdown();

                }
                System.clearProperty("games.stockfish.path");
            }
        });
        System.out.println("All " + passed + " regression scenarios passed.");
    }
}
