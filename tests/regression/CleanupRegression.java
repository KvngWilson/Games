import common.GameResultRecorder;
import common.RatingSystem;
import common.SessionOutcome;
import java.nio.file.Files;

public final class CleanupRegression {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void chessMove(Chess.ChessSession session, String from, String to) {
        check(session.submit(new Chess.ChessSession.Action(session.nextPlayer(),
                new Chess.Position(from), new Chess.Position(to), Chess.Board.Promotion.QUEEN))
                == Chess.ChessSession.Result.ACCEPTED, "Legal move rejected: " + from + to);
    }

    public static void main(String[] args) throws Exception {
        var chess = new Chess.ChessSession();
        var snapshot = chess.snapshot();
        snapshot.setPieceAt(new Chess.Position("e2"), null);
        check(chess.snapshot().getPiece(new Chess.Position("e2")) != null, "Chess board leaked");
        for (int cycle = 1; cycle <= 4; cycle++) {
            chessMove(chess, "g1", "f3");
            chessMove(chess, "g8", "f6");
            chessMove(chess, "f3", "g1");
            chessMove(chess, "f6", "g8");
            check(chess.canClaimDraw() == (cycle >= 2), "Threefold claim state");
            check(chess.isFinished() == (cycle == 4), "Fivefold automatic draw");
        }
        check(chess.outcome().reason() == SessionOutcome.Reason.REPETITION, "Repetition outcome");
        try {
            chess.history().clear();
            throw new AssertionError("Mutable Chess history");
        } catch (UnsupportedOperationException expected) { }
        var fifty = Chess.ChessSession.fromFen("7k/8/8/8/8/8/8/KR6 w - - 99 1");
        chessMove(fifty, "b1", "b2");
        check(fifty.canClaimDraw() && fifty.snapshot().halfmoveClock() == 100, "50-move claim");
        var seventyFive = Chess.ChessSession.fromFen("7k/8/8/8/8/8/8/KR6 w - - 149 1");
        chessMove(seventyFive, "b1", "b2");
        check(seventyFive.outcome().reason() == SessionOutcome.Reason.MOVE_LIMIT, "75-move auto draw");
        var pawn = Chess.ChessSession.fromFen("7k/8/8/8/8/8/P7/K7 w - - 99 1");
        chessMove(pawn,"a2","a3");
        check(!pawn.canClaimDraw() && pawn.snapshot().halfmoveClock() == 0, "Pawn resets draw clock");

        var shogi = new Shogi.ShogiSession();
        var state = shogi.snapshot();
        state.board().setPiece(new Shogi.Position(6,0), null);
        state.sente().addToHand(new Shogi.pieces.Pawn(Shogi.Color.BLACK));
        check(shogi.snapshot().board().getPiece(new Shogi.Position(6,0)) != null
                && shogi.snapshot().sente().getHandCounts().isEmpty(), "Shogi state leaked");
        check(shogi.submit(new Shogi.ShogiSession.Play(Shogi.Color.BLACK,
                new Shogi.Position(6,0), new Shogi.Position(5,0), false))
                == Shogi.ShogiSession.Result.ACCEPTED, "Shogi session state corrupted");
        check(!shogi.kifu().isEmpty() && shogi.statistics().contains("Total Moves: 1"), "History presentation");

        var directory = Files.createTempDirectory("rating-isolation");
        var chessFile = directory.resolve("chess.v1");
        var shogiFile = directory.resolve("shogi.v1");
        try {
            System.setProperty("games.chess.ratings.path", chessFile.toString());
            System.setProperty("games.shogi.ratings.path", shogiFile.toString());
            var result = new GameResultRecorder();
            var ratings = RatingSystem.forGame("chess");
            var outcome = new SessionOutcome<>(Chess.Color.WHITE, SessionOutcome.Reason.RESIGNATION);
            check(result.record(outcome, Chess.Color.WHITE, ratings, "A", "B"), "Result not rated");
            check(!result.record(outcome, Chess.Color.WHITE, ratings, "A", "B"), "Duplicate result rated");
            check(Files.exists(chessFile) && RatingSystem.forGame("chess").getPlayerRating("A")==1616,
                    "Configured rating store not saved");
            check(!Files.exists(shogiFile) && RatingSystem.forGame("shogi").getPlayerRating("A")==1600,
                    "Ratings crossed game boundary");
            Files.writeString(chessFile, "invalid data");
            RatingSystem.forGame("chess").recordGameResult("A","B",RatingSystem.GameResult.DRAW);
            check(Files.readString(chessFile).equals("invalid data"), "Invalid store overwritten");
        } finally {
            System.clearProperty("games.chess.ratings.path");
            System.clearProperty("games.shogi.ratings.path");
            Files.deleteIfExists(chessFile);
            Files.deleteIfExists(shogiFile);
            Files.deleteIfExists(directory);
        }
        System.out.println("PASS cleanup: session isolation, draw thresholds, rating store isolation");
    }
}
