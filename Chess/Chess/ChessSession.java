package Chess;

import common.GameSession;
import common.SessionOutcome;
import common.SessionOutcome.Reason;
import java.util.List;

/** Authoritative game transaction; the lower-level Board remains usable for analysis. */
public final class ChessSession implements GameSession<Board, ChessSession.Action, ChessSession.Result> {
    public record Action(Color actor, Position from, Position to, Board.Promotion promotion) {}
    public enum Result { ACCEPTED, INVALID, EXPIRED, FINISHED }
    private final Board board;
    private final MoveHistory history = new MoveHistory();
    private final DrawChecker draws = new DrawChecker(history);
    private final common.MoveClock<Color> clock;
    private SessionOutcome<Color> outcome;
    public ChessSession() { this(new Board(), null); }
    public ChessSession(common.MoveClock<Color> clock) { this(new Board(),clock); }
    ChessSession(Board board, common.MoveClock<Color> clock) {
        this.board=board; this.clock=clock;
        draws.recordInitialPosition(board.getRepetitionKey());
    }
    @Override public synchronized Board snapshot() { return board.clone(); }
    public synchronized Color nextPlayer() { return board.getSideToMove(); }
    public synchronized List<Move> history() { return List.copyOf(history.getAllMoves()); }
    MoveHistory historyView() { return history; }
    DrawChecker drawView() { return draws; }
    @Override public synchronized boolean isFinished() { return outcome!=null; }
    public synchronized SessionOutcome<Color> outcome() { return outcome; }
    private static Color other(Color c) { return c==Color.WHITE?Color.BLACK:Color.WHITE; }
    public synchronized void startClock() { if (clock!=null && outcome==null) clock.start(nextPlayer()); }
    public synchronized boolean expireIfNeeded() {
        if (outcome==null && clock!=null && clock.expired(nextPlayer())) finish(other(nextPlayer()),Reason.TIMEOUT);
        return outcome!=null && outcome.reason()==Reason.TIMEOUT;
    }
    public synchronized void finish(Color winner, Reason reason) {
        if (outcome!=null) return;
        outcome=new SessionOutcome<>(winner,reason);
        if (clock!=null) clock.endClock();
    }
    @Override public synchronized Result submit(Action action) {
        if (isFinished()) return Result.FINISHED;
        if (expireIfNeeded()) return Result.EXPIRED;
        if (action==null || action.actor()!=nextPlayer() || action.promotion()==null ||
            !board.isLegalMove(action.from(),action.to()) ||
            board.getPiece(action.from()).getColor()!=action.actor()) return Result.INVALID;
        var moving=board.getPiece(action.from()); var captured=board.getCapturedPiece(action.from(),action.to());
        if (clock!=null && !clock.completeMove(action.actor())) {
            finish(other(action.actor()),Reason.TIMEOUT); return Result.EXPIRED;
        }
        if (!board.movePiece(action.from(),action.to(),action.promotion())) throw new IllegalStateException("Validated move failed");
        Move move=new Move(action.from(),action.to(),moving,captured);
        history.addMove(move); draws.updateAfterMove(move,board.getRepetitionKey());
        Color next=nextPlayer();
        if (!board.hasLegalMoves(next)) {
            if (board.isInCheck(next)) finish(action.actor(),Reason.NO_LEGAL_MOVE);
            else finish(null,Reason.STALEMATE);
        } else if (draws.isFivefoldRepetition()) finish(null,Reason.REPETITION);
        else if (draws.isSeventyFiveMoveRuleDraw()) finish(null,Reason.MOVE_LIMIT);
        else startClock();
        return Result.ACCEPTED;
    }
}
