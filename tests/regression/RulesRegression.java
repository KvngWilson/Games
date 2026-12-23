
public final class RulesRegression {

    public static void main(String[] args) {
        Chess.Board b = new Chess.Board();
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                b.setPieceAt(new Chess.Position(r, c), null);
            }
        }
        b.setPieceAt(new Chess.Position("h1"), new Chess.pieces.King(Chess.Color.WHITE));
        b.setPieceAt(new Chess.Position("h8"), new Chess.pieces.King(Chess.Color.BLACK));
        b.setPieceAt(new Chess.Position("a7"), new Chess.pieces.Pawn(Chess.Color.WHITE));
        if (!b.movePiece(new Chess.Position("a7"), new Chess.Position("a8"), Chess.Board.Promotion.KNIGHT) || !(b.getPiece(new Chess.Position("a8")) instanceof Chess.pieces.Knight)) {
            throw new AssertionError("promotion");
        }
        Go.Board g = new Go.Board(3, Go.Board.KoRule.POSITIONAL_SUPERKO);
        g.play(new Go.Position(0, 0), Go.Stone.BLACK);
        g.play(new Go.Position(2, 2), Go.Stone.WHITE);
        Go.Board.Score score = g.score(Go.Board.ScoringRule.AREA, 6.5, java.util.Set.of());
        if (score.black() != 1 || score.white() != 7.5) {
            throw new AssertionError("area score");
        }
        Go.Board ko = new Go.Board(5, Go.Board.KoRule.POSITIONAL_SUPERKO);
        for (int[] p : new int[][]{{0, 1}, {1, 0}, {2, 1}}) {
            ko.placeStone(new Go.Position(p[0], p[1]), Go.Stone.BLACK);
        }
        for (int[] p : new int[][]{{1, 1}, {0, 2}, {2, 2}, {1, 3}}) {
            ko.placeStone(new Go.Position(p[0], p[1]), Go.Stone.WHITE);
        }
        if (ko.play(new Go.Position(1, 2), Go.Stone.BLACK) != Go.Board.MoveResult.OK) {
            throw new AssertionError("ko setup");
        }
        ko.pass();
        String before = ko.positionKey();
        if (ko.play(new Go.Position(1, 1), Go.Stone.WHITE) != Go.Board.MoveResult.SUPERKO || !before.equals(ko.positionKey())) {
            throw new AssertionError("positional superko");
        }
        Go.Board dead = new Go.Board(3);
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                dead.placeStone(new Go.Position(r, c), r == 1 && c == 1 ? Go.Stone.WHITE : Go.Stone.BLACK);
            }
        }
        Go.Board.Score adjudicated = dead.score(Go.Board.ScoringRule.TERRITORY, 0, java.util.Set.of(new Go.Position(1, 1)));
        if (adjudicated.black() != 2 || dead.getStoneAt(new Go.Position(1, 1)) != Go.Stone.WHITE) {
            throw new AssertionError("dead stone scoring isolation");
        }
        Shogi.RepetitionTracker tracker = new Shogi.RepetitionTracker();
        tracker.record("a", null, false);
        for (int i = 0; i < 3; i++) {
            tracker.record("b", Shogi.Color.BLACK, true);
            var result = tracker.record("a", Shogi.Color.WHITE, false);
            if (i == 2 && result != Shogi.RepetitionTracker.Outcome.BLACK_LOSES) {
                throw new AssertionError("perpetual check");
        
            }}
        System.out.println("PASS atomic underpromotion, area/dead-stone scoring, positional superko and Shogi perpetual check");
    }
}
