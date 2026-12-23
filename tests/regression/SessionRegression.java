
public final class SessionRegression {

    public static void main(String[] args) {
        Go.GoSession s = new Go.GoSession(9);
        var p = new Go.Position(0, 0);
        if (s.submit(new Go.GoSession.Place(p)) != Go.Board.MoveResult.OK || s.nextPlayer() != Go.Stone.WHITE) {
            throw new AssertionError("turn");
        }
        s.snapshot().removeStone(p);
        if (s.submit(new Go.GoSession.Place(p)) != Go.Board.MoveResult.OCCUPIED || s.history().size() != 1) {
            throw new AssertionError("snapshot isolation");
        }
        s.submit(new Go.GoSession.Pass());
        s.submit(new Go.GoSession.Pass());
        if (s.isFinished() || s.phase() != Go.GoSession.Phase.SCORING) {
            throw new AssertionError("scoring phase");
        }
        s.submit(new Go.GoSession.AcceptScore());
        s.submit(new Go.GoSession.AcceptScore());
        if (!s.isFinished() || s.submit(new Go.GoSession.Place(new Go.Position(1, 1))) != Go.Board.MoveResult.INVALID) {
            throw new AssertionError("terminal state");
        }
        Shogi.Board b = new Shogi.Board();
        b.setupInitialPosition();
        Shogi.Player player = new Shogi.Player("Sente", Shogi.Color.BLACK);
        if (b.play(player, new Shogi.Position(6, 0), new Shogi.Position(5, 0), false) == null) {
            throw new AssertionError("shared Shogi move");
        }
        System.out.println("PASS isolated Go session and shared Shogi move application");
    }
}
