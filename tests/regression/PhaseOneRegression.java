import common.*;
import java.nio.file.Files;
import java.util.Scanner;

public final class PhaseOneRegression {
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static Chess.ChessSession.Result chess(Chess.ChessSession s,Chess.Color side,String from,String to){
        return s.submit(new Chess.ChessSession.Action(side,new Chess.Position(from),new Chess.Position(to),Chess.Board.Promotion.QUEEN));
    }
    static final class Clock implements MoveClock<Chess.Color>{
        boolean expired, running; Chess.Color active;
        public void start(Chess.Color p){running=true;active=p;}
        public boolean completeMove(Chess.Color p){boolean valid=running&&active==p&&!expired;running=false;return valid;}
        public long getRemainingTime(Chess.Color p){return expired&&p==active?0:100;}
        public void endClock(){running=false;}
    }
    public static void main(String[] args)throws Exception{
        Clock clock=new Clock(); var timed=new Chess.ChessSession(clock); timed.startClock();
        String initial=timed.snapshot().getFEN(); clock.expired=true;
        check(chess(timed,Chess.Color.WHITE,"e2","e4")==Chess.ChessSession.Result.EXPIRED,"flagged move");
        check(timed.history().isEmpty()&&timed.snapshot().getFEN().equals(initial),"flagged move mutated state");
        check(timed.outcome().winner()==Chess.Color.BLACK,"timeout winner");
        var chess=new Chess.ChessSession();
        check(chess(chess,Chess.Color.BLACK,"e7","e5")==Chess.ChessSession.Result.INVALID,"wrong side");
        check(chess(chess,Chess.Color.WHITE,"f2","f3")==Chess.ChessSession.Result.ACCEPTED,"f3");
        check(chess(chess,Chess.Color.WHITE,"g2","g4")==Chess.ChessSession.Result.INVALID,"repeated side");
        check(chess(chess,Chess.Color.BLACK,"e7","e5")==Chess.ChessSession.Result.ACCEPTED,"e5");
        check(chess(chess,Chess.Color.WHITE,"g2","g4")==Chess.ChessSession.Result.ACCEPTED,"g4");
        check(chess(chess,Chess.Color.BLACK,"d8","h4")==Chess.ChessSession.Result.ACCEPTED,"mate move");
        check(chess.isFinished()&&chess.outcome().winner()==Chess.Color.BLACK,"mate outcome");
        check(chess.history().getLast().getNotation().equals("Qh4#"),"SAN mate");
        check(chess(chess,Chess.Color.WHITE,"e2","e4")==Chess.ChessSession.Result.FINISHED,"move after mate");
        check(Chess.ChessRecord.decode(Chess.ChessRecord.encode(chess)).snapshot().getFEN().equals(chess.snapshot().getFEN()),"chess roundtrip");
        var promote=Chess.ChessSession.fromFen("7k/P7/8/8/8/8/8/7K w - - 0 1");
        check(promote.submit(new Chess.ChessSession.Action(Chess.Color.WHITE,new Chess.Position("a7"),new Chess.Position("a8"),Chess.Board.Promotion.KNIGHT))==Chess.ChessSession.Result.ACCEPTED,"promote");
        check(promote.history().getFirst().uci().equals("a7a8n"),"promotion record");
        check(Chess.ChessRecord.decode(Chess.ChessRecord.encode(promote)).snapshot().getPiece(new Chess.Position("a8")) instanceof Chess.pieces.Knight,"underpromotion replay");
        try {Chess.ChessRecord.decode("GAMES/1 CHESS\n"+initial+"\ne7e5\n");throw new AssertionError("wrong side record");}catch(IllegalArgumentException expected){}
        var shogi=new Shogi.ShogiSession();
        check(shogi.submit(new Shogi.ShogiSession.Play(Shogi.Color.WHITE,new Shogi.Position(2,0),new Shogi.Position(3,0),false))==Shogi.ShogiSession.Result.INVALID,"Shogi wrong side");
        check(shogi.submit(new Shogi.ShogiSession.Play(Shogi.Color.BLACK,new Shogi.Position(6,0),new Shogi.Position(5,0),false))==Shogi.ShogiSession.Result.ACCEPTED,"Shogi move");
        check(shogi.submit(new Shogi.ShogiSession.Play(Shogi.Color.WHITE,new Shogi.Position(2,0),new Shogi.Position(3,0),false))==Shogi.ShogiSession.Result.ACCEPTED,"Shogi reply");
        check(Shogi.ShogiRecord.decode(Shogi.ShogiRecord.encode(shogi)).sfen().equals(shogi.sfen()),"Shogi roundtrip");
        var go=new Go.GoSession(9,Go.Board.KoRule.SIMPLE,Go.Board.ScoringRule.AREA,7.5);
        var point=new Go.Position(0,0);
        go.submit(new Go.GoSession.Place(point));go.submit(new Go.GoSession.Pass());go.submit(new Go.GoSession.Pass());
        check(go.phase()==Go.GoSession.Phase.SCORING,"Go scoring");
        go.submit(new Go.GoSession.AcceptScore());go.submit(new Go.GoSession.MarkDead(point));go.submit(new Go.GoSession.AcceptScore());
        check(!go.isFinished(),"proposal change clears approvals");
        go.submit(new Go.GoSession.Resume());
        check(go.phase()==Go.GoSession.Phase.PLAY&&go.nextPlayer()==Go.Stone.WHITE,"resume restores turn");
        go.submit(new Go.GoSession.Pass());go.submit(new Go.GoSession.Pass());go.submit(new Go.GoSession.AcceptScore());go.submit(new Go.GoSession.AcceptScore());
        var restored=Go.GoRecord.decode(Go.GoRecord.encode(go));
        check(restored.isFinished()&&restored.score().equals(go.score())&&restored.komi()==7.5,"Go record");
        var temp=Files.createTempFile("ratings-test",".v1");
        try{
            var ratings=new LocalRatingSystem(temp.toString());
            var white=new LocalPlayerProfile("White Player");var black=new LocalPlayerProfile("Black Player");
            var recorder=new GameResultRecorder();
            check(recorder.record(chess.outcome(),Chess.Color.WHITE,ratings,white,black),"first outcome");
            check(!recorder.record(chess.outcome(),Chess.Color.WHITE,ratings,white,black),"duplicate result");
            check(white.getEloRating()==ratings.getPlayerRating("White Player"),"no double rating delta");
            check(ratings.saveRatings(),"save rating");var reload=new LocalRatingSystem(temp.toString());
            check(reload.loadRatings()&&reload.getPlayerRating("White Player")==white.getEloRating(),"load ratings");
            Files.writeString(temp,"garbage");check(!reload.loadRatings()&&reload.getPlayerRating("White Player")==white.getEloRating(),"invalid rating file mutates state");
        }finally{Files.deleteIfExists(temp);}
        check(Chess.GameAnalysis.scoreForWhite(-100,"8/8/8/8/8/8/8/8 b - - 0 1")==100,"score normalization");
        // Slow input and startup scanner regression (no process/GUI dependency).
        var previous=System.in;
        var data=new java.io.FilterInputStream(new java.io.ByteArrayInputStream("e2 e4\nquit\n".getBytes())){
            boolean delayed;
            @Override public int read(byte[] b,int off,int n)throws java.io.IOException{
                if(!delayed){delayed=true;try{Thread.sleep(275);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
                return super.read(b,off,n);
            }
        };
        var oldOut=System.out;
        try{
            System.setIn(data);System.setOut(new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
            var game=new Chess.ChessGame(true,75);game.start(new Scanner(System.in));
            check(game.getMoveHistory().getTotalMoves()==0,"late console move");
        }finally{System.setIn(previous);System.setOut(oldOut);}
        System.out.println("PASS phase-one session, clock, record, scoring and result regressions");
    }
}
