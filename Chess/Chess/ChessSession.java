package Chess;

import common.GameSession;
import common.SessionOutcome;
import common.SessionOutcome.Reason;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/**
 * Authoritative game transaction; the lower-level Board remains usable for
 * analysis.
 */
public final class ChessSession implements GameSession<Board, ChessSession.Action, ChessSession.Result> {
    public record Action(Color actor, Position from, Position to, Board.Promotion promotion) {
    }

    public enum Result {
        ACCEPTED, INVALID, EXPIRED, FINISHED
    }

    private final Board board;
    private final String initialFen;
    private final MoveHistory history = new MoveHistory();
    private final Map<String, Integer> repetitions = new HashMap<>();
    private final common.MoveClock<Color> clock;
    private SessionOutcome<Color> outcome;

    public ChessSession() {
        this(new Board(), null);
    }

    public ChessSession(common.MoveClock<Color> clock) {
        this(new Board(), clock);
    }

    private ChessSession(Board board, common.MoveClock<Color> clock) {
        this.board = board;
        this.clock = clock;
        initialFen = board.getFEN();
        repetitions.put(board.getRepetitionKey(), 1);
    }

    public static ChessSession fromFen(String fen) {
        return new ChessSession(Board.fromFEN(fen), null);
    }

    public String initialFen() {
        return initialFen;
    }

    @Override
    public synchronized Board snapshot() {
        return board.clone();
    }

    public synchronized Color nextPlayer() {
        return board.getSideToMove();
    }

    public synchronized List<Move> history() {
        return List.copyOf(history.getAllMoves());
    }

    public synchronized String pgn() {
        return history.getPGNNotation();
    }

    public synchronized String drawStatus() {
        int max = repetitions.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        return "50-move rule halfmoves: " + board.halfmoveClock() + "/100\nMax position repetition: " + max + "/3";
    }

    public synchronized boolean canClaimDraw() {
        return board.halfmoveClock() >= 100 || repetitions.getOrDefault(board.getRepetitionKey(), 0) >= 3;
    }

    @Override
    public synchronized boolean isFinished() {
        return outcome != null;
    }

    public synchronized SessionOutcome<Color> outcome() {
        return outcome;
    }

    private static Color other(Color c) {
        return c == Color.WHITE ? Color.BLACK : Color.WHITE;
    }

    public synchronized void startClock() {
        if (clock != null && outcome == null)
            clock.start(nextPlayer());
    }

    public synchronized boolean expireIfNeeded() {
        if (outcome == null && clock != null && clock.expired(nextPlayer()))
            finish(other(nextPlayer()), Reason.TIMEOUT);
        return outcome != null && outcome.reason() == Reason.TIMEOUT;
    }

    public synchronized void finish(Color winner, Reason reason) {
        if (outcome != null)
            return;
        outcome = new SessionOutcome<>(winner, reason);
        if (clock != null)
            clock.endClock();
    }

    @Override
    public synchronized Result submit(Action action) {
        if (isFinished())
            return Result.FINISHED;
        if (expireIfNeeded())
            return Result.EXPIRED;
        if (action == null || action.actor() != nextPlayer() || action.promotion() == null ||
                !board.isLegalMove(action.from(), action.to()) ||
                board.getPiece(action.from()).getColor() != action.actor())
            return Result.INVALID;
        Board before = board.clone();
        if (clock != null && !clock.completeMove(action.actor())) {
            finish(other(action.actor()), Reason.TIMEOUT);
            return Result.EXPIRED;
        }
        if (!board.movePiece(action.from(), action.to(), action.promotion()))
            throw new IllegalStateException("Validated move failed");
        Move move = Move.describe(before, board, action.from(), action.to(), action.promotion());
        history.addMove(move);
        int repetitionsOfPosition = repetitions.merge(board.getRepetitionKey(), 1, Integer::sum);
        Color next = nextPlayer();
        if (!board.hasLegalMoves(next)) {
            if (board.isInCheck(next))
                finish(action.actor(), Reason.NO_LEGAL_MOVE);
            else
                finish(null, Reason.STALEMATE);
        } else if (repetitionsOfPosition >= 5)
            finish(null, Reason.REPETITION);
        else if (board.halfmoveClock() >= 150)
            finish(null, Reason.MOVE_LIMIT);
        else
            startClock();
        return Result.ACCEPTED;
    }
}
