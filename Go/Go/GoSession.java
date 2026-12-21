package Go;
import common.GameSession;
import java.util.*;

/** Single owner of Go turn order, terminal state and immutable move history. */
public final class GoSession implements GameSession<Board, GoSession.Action, Board.MoveResult> {
    public sealed interface Action permits Place, Pass, Resign {}
    public record Place(Position position) implements Action {}
    public record Pass() implements Action {}
    public record Resign() implements Action {}
    public record Turn(Stone color, Action action) {}
    private final Board board;
    private final Board.KoRule koRule;
    private final List<Turn> history = new ArrayList<>();
    private Stone next=Stone.BLACK;
    private int passes;
    private boolean finished;
    private Stone resigned;
    public GoSession(int size) { this(size, Board.KoRule.SIMPLE); }
    public GoSession(int size, Board.KoRule koRule) { this.koRule=koRule; board=new Board(size,koRule); }
    @Override public Board snapshot() { return board.copy(); }
    public Board.KoRule koRule() { return koRule; }
    public Stone nextPlayer() { return next; }
    public List<Turn> history() { return List.copyOf(history); }
    public Stone resignedPlayer() { return resigned; }
    @Override public boolean isFinished() { return finished; }
    @Override public Board.MoveResult submit(Action action) {
        if (finished || action==null) return Board.MoveResult.INVALID;
        if (action instanceof Place place) {
            Board.MoveResult result=board.play(place.position(),next);
            if (result!=Board.MoveResult.OK) return result;
            passes=0;
        } else if (action instanceof Pass) {
            board.pass(); finished=++passes>=2;
        } else if (action instanceof Resign) { resigned=next; finished=true; }
        history.add(new Turn(next,action));
        next=next.opposite();
        return Board.MoveResult.OK;
    }
}
