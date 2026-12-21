public final class RulesRegression {
    public static void main(String[] args) {
        Chess.Board b=new Chess.Board();
        for(int r=0;r<8;r++)for(int c=0;c<8;c++)b.setPieceAt(new Chess.Position(r,c),null);
        b.setPieceAt(new Chess.Position("h1"),new Chess.pieces.King(Chess.Color.WHITE));
        b.setPieceAt(new Chess.Position("h8"),new Chess.pieces.King(Chess.Color.BLACK));
        b.setPieceAt(new Chess.Position("a7"),new Chess.pieces.Pawn(Chess.Color.WHITE));
        if(!b.movePiece(new Chess.Position("a7"),new Chess.Position("a8"),Chess.Board.Promotion.KNIGHT)||!(b.getPieceAt(new Chess.Position("a8")) instanceof Chess.pieces.Knight))throw new AssertionError("promotion");
        Go.Board g=new Go.Board(3,Go.Board.KoRule.POSITIONAL_SUPERKO);
        g.play(new Go.Position(0,0),Go.Stone.BLACK); g.play(new Go.Position(2,2),Go.Stone.WHITE);
        Go.Board.Score score=g.score(Go.Board.ScoringRule.AREA,6.5,java.util.Set.of());
        if(score.black()!=1||score.white()!=7.5)throw new AssertionError("area score");
        Shogi.RepetitionTracker tracker=new Shogi.RepetitionTracker();
        tracker.record("a",null,false);
        for(int i=0;i<3;i++){tracker.record("b",Shogi.Color.BLACK,true);var result=tracker.record("a",Shogi.Color.WHITE,false);if(i==2&&result!=Shogi.RepetitionTracker.Outcome.BLACK_LOSES)throw new AssertionError("perpetual check");}
        System.out.println("PASS atomic underpromotion, area scoring and Shogi perpetual check");
    }
}
