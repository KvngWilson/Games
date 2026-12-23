package Go;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import common.GameSession;

/**
 * Owns play and negotiated scoring. A changed proposal invalidates both
 * approvals.
 */
public final class GoSession implements GameSession<Board, GoSession.Action, Board.MoveResult> {

    public sealed interface Action permits Place, Pass, Resign, MarkDead, AcceptScore, Resume {
    }

    public record Place(Position position) implements Action {}

    public record Pass() implements Action {}

    public record Resign() implements Action {}

    public record MarkDead(Position position) implements Action {}

    public record AcceptScore() implements Action {}

    public record Resume() implements Action {}

    public record Turn(Stone color, Action action) {}

    public enum Phase {
        PLAY, SCORING, FINISHED
    }
    private final Board board;
    private final Board.KoRule koRule;
    private final Board.ScoringRule scoringRule;
    private final double komi;
    private final List<Turn> history = new ArrayList<>();
    private final Set<Position> dead = new HashSet<>();
    private final Set<Stone> approvals = EnumSet.noneOf(Stone.class);
    private Stone next = Stone.BLACK;
    private int passes;
    private Stone resumePlayer;
    private Phase phase = Phase.PLAY;
    private Stone resigned;

    public GoSession(int size) {
        this(size, Board.KoRule.SIMPLE);
    }

    public GoSession(int size, Board.KoRule koRule) {
        this(size, koRule, Board.ScoringRule.TERRITORY, 6.5);
    }

    public GoSession(int size, Board.KoRule koRule, Board.ScoringRule rule, double komi) {
        this.koRule = Objects.requireNonNull(koRule);
        scoringRule = Objects.requireNonNull(rule);
        if (!Double.isFinite(komi)) {
            throw new IllegalArgumentException("Invalid komi");
        }
        this.komi = komi;
        board = new Board(size, koRule);
    }

    @Override
    public Board snapshot() {
        return board.copy();
    }

    public Board.KoRule koRule() {
        return koRule;
    }

    public Board.ScoringRule scoringRule() {
        return scoringRule;
    }

    public double komi() {
        return komi;
    }

    public Stone nextPlayer() {
        return next;
    }

    public List<Turn> history() {
        return List.copyOf(history);
    }

    public Stone resignedPlayer() {
        return resigned;
    }

    public Phase phase() {
        return phase;
    }

    public Set<Position> deadStones() {
        return Set.copyOf(dead);
    }

    public Board.Score score() {
        return board.score(scoringRule, komi, dead);
    }

    @Override
    public boolean isFinished() {
        return phase == Phase.FINISHED;
    }

    @Override
    public Board.MoveResult submit(Action action) {
        if (isFinished() || action == null) {
            return Board.MoveResult.INVALID;
        }
        if (action instanceof Resign) {
            resigned = next;
            phase = Phase.FINISHED;
        } else if (phase == Phase.SCORING) {
            if (action instanceof MarkDead mark) {
                if (mark.position() == null) {
                    return Board.MoveResult.INVALID;
                }
                var group = board.findGroup(mark.position());
                if (group.isEmpty()) {
                    return Board.MoveResult.INVALID;
                }
                if (dead.containsAll(group)) {
                    dead.removeAll(group);
                } else {
                    dead.addAll(group);
                }
                approvals.clear();
                history.add(new Turn(next, action));
                return Board.MoveResult.OK;
            } else if (action instanceof AcceptScore) {
                approvals.add(next);
                if (approvals.size() == 2) {
                    phase = Phase.FINISHED;
                }
            } else if (action instanceof Resume) {
                history.add(new Turn(next, action));
                dead.clear();
                approvals.clear();
                passes = 0;
                phase = Phase.PLAY;
                next = resumePlayer;
                return Board.MoveResult.OK;
            } else {
                return Board.MoveResult.INVALID;
            }
        } else if (action instanceof Place place) {
            Board.MoveResult result = board.play(place.position(), next);
            if (result != Board.MoveResult.OK) {
                return result;
            }
            passes = 0;
        } else if (action instanceof Pass) {
            board.pass();
            if (++passes >= 2) {
                phase = Phase.SCORING;
                resumePlayer = next.opposite();
            }
        } else {
            return Board.MoveResult.INVALID;
        }
        history.add(new Turn(next, action));
        next = next.opposite();
        return Board.MoveResult.OK;
    }
}
