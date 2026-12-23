package Shogi;

import java.util.List;

import common.GameSession;
import common.SessionOutcome;
import common.SessionOutcome.Reason;

/**
 * Owns board movement, hands, repetition and terminal state.
 */
public final class ShogiSession implements GameSession<SfenCodec.State, ShogiSession.Action, ShogiSession.Result> {

    public sealed interface Action permits Play, Drop {

        Color actor();
    }

    public record Play(Color actor, Position from, Position to, boolean promote) implements Action {}

    public record Drop(Color actor, String code, Position to) implements Action {}

    public enum Result {
        ACCEPTED, INVALID, EXPIRED, FINISHED
    }
    private final Board board;
    private final Player sente, gote;
    private final common.MoveClock<Color> clock;
    private final MoveHistory history = new MoveHistory();
    private final RepetitionTracker repetitions = new RepetitionTracker();
    private Color next = Color.BLACK;
    private SessionOutcome<Color> outcome;

    public ShogiSession() {
        this(new Board(), new Player("Sente", Color.BLACK), new Player("Gote", Color.WHITE), null);
    }

    public ShogiSession(common.MoveClock<Color> clock) {
        this(new Board(), new Player("Sente", Color.BLACK), new Player("Gote", Color.WHITE), clock);
    }

    private ShogiSession(Board board, Player sente, Player gote, common.MoveClock<Color> clock) {
        this.board = board;
        this.sente = sente;
        this.gote = gote;
        this.clock = clock;
        board.setupInitialPosition();
        repetitions.record(board, sente, gote, next);
    }

    @Override
    public synchronized SfenCodec.State snapshot() {
        return SfenCodec.decode(sfen());
    }

    public synchronized String sfen() {
        return SfenCodec.encode(board, sente, gote, next, history.getTotalMoves() + 1);
    }

    public synchronized Color nextPlayer() {
        return next;
    }

    public synchronized List<Move> history() {
        return List.copyOf(history.getAllMoves());
    }

    public synchronized String kifu() {
        return history.getKIFUNotation();
    }

    public synchronized String statistics() {
        return history.getStatistics();
    }

    @Override
    public synchronized boolean isFinished() {
        return outcome != null;
    }

    public synchronized SessionOutcome<Color> outcome() {
        return outcome;
    }

    private static Color other(Color c) {
        return c == Color.BLACK ? Color.WHITE : Color.BLACK;
    }

    private Player player(Color c) {
        return c == Color.BLACK ? sente : gote;
    }

    public synchronized void startClock() {
        if (clock != null && outcome == null) {
            clock.start(next);
    
        }}

    public synchronized boolean expireIfNeeded() {
        if (outcome == null && clock != null && clock.expired(next)) {
            finish(other(next), Reason.TIMEOUT);
        }
        return outcome != null && outcome.reason() == Reason.TIMEOUT;
    }

    public synchronized void finish(Color winner, Reason reason) {
        if (outcome != null) {
            return;
        }
        outcome = new SessionOutcome<>(winner, reason);
        if (clock != null) {
            clock.endClock();
        }
    }

    @Override
    public synchronized Result submit(Action action) {
        if (isFinished()) {
            return Result.FINISHED;
        }
        if (expireIfNeeded()) {
            return Result.EXPIRED;
        }
        if (action == null || action.actor() != next) {
            return Result.INVALID;
        }
        Player current = player(next);
        if (action instanceof Play p) {
            if (!board.isLegalMove(p.from(), p.to(), next) || (p.promote() && !board.canPromoteMove(p.from(), p.to()))) {
                return Result.INVALID;
            }
        } else if (action instanceof Drop d) {
            if (d.code() == null || !board.isLegalDrop(current.getFromHand(d.code()), d.to(), next)) {
                return Result.INVALID;
            }
        }
        if (clock != null && !clock.completeMove(next)) {
            finish(other(next), Reason.TIMEOUT);
            return Result.EXPIRED;
        }
        Move move = switch (action) {
            case Play p ->
                board.play(current, p.from(), p.to(), p.promote());
            case Drop d ->
                board.drop(current, d.code(), d.to());
        };
        if (move == null) {
            throw new IllegalStateException("Validated move failed");
        }
        history.addMove(move);
        Color mover = next;
        next = other(next);
        if (!board.hasLegalMoves(player(next))) {
            finish(mover, Reason.NO_LEGAL_MOVE); 
        }else {
            switch (repetitions.record(board, sente, gote, next)) {
                case DRAW ->
                    finish(null, Reason.REPETITION);
                case BLACK_LOSES ->
                    finish(Color.WHITE, Reason.PERPETUAL_CHECK);
                case WHITE_LOSES ->
                    finish(Color.BLACK, Reason.PERPETUAL_CHECK);
                case ONGOING ->
                    startClock();
            }
        }
        return Result.ACCEPTED;
    }
}
